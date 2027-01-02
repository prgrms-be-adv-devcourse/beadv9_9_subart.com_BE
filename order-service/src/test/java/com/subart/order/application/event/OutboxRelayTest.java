package com.subart.order.application.event;

import com.subart.common.event.EventMessage;
import com.subart.common.event.EventTopics;
import com.subart.common.event.EventType;
import com.subart.common.event.PaymentConfirmed;
import com.subart.common.event.ServiceName;
import com.subart.order.TestIds;
import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 저장한 이벤트가 실제 PostgreSQL에서 실제 Kafka로 나가는지 본다. 1초마다 도는 스케줄러는 끄고 릴레이를 직접 부른다.
// 멈춘 Kafka를 오래 기다리지 않도록 시간 제한을 줄이고, 큰 이벤트를 만들기 쉽게 메시지의 한도를 2,000바이트로 낮춘다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.producer.acks=all",
        "spring.kafka.producer.properties.max.block.ms=2000",
        "spring.kafka.producer.properties.request.timeout.ms=1000",
        "spring.kafka.producer.properties.delivery.timeout.ms=2000",
        "spring.kafka.producer.properties.max.request.size=2000"
})
class OutboxRelayTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0")
            .withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");

    private final Instant occurredAt = Instant.parse("2026-12-31T01:00:00Z");
    private final Long paymentId = TestIds.next();
    private final Long otherPaymentId = TestIds.next();

    @Autowired
    private OutboxRelay relay;

    @Autowired
    private RelayLock lock;

    @Autowired
    private OutboxEventRepository outboxEvents;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM outbox_event");
    }

    @Test
    @DisplayName("저장한 이벤트가 정해진 토픽과 키, 공통 모양으로 나가고 보낸 시각이 남는다. 다시 불러도 또 보내지 않는다")
    void sendsStoredEvent() {
        PaymentConfirmed payload = payment(paymentId, 1);
        OutboxEvent event = save(EventType.PAYMENT_CONFIRMED, paymentId, 1, paymentId, jsonMapper.writeValueAsString(payload));

        relay.relay();
        relay.relay();

        List<ConsumerRecord<String, String>> sent = read(EventTopics.PAYMENT, paymentId);
        assertThat(sent).hasSize(1);
        EventMessage<PaymentConfirmed> message = jsonMapper.readValue(sent.getFirst().value(), new TypeReference<>() {
        });
        assertThat(message).isEqualTo(EventMessage.of(EventType.PAYMENT_CONFIRMED, event.getEventId(), ServiceName.ORDER_SERVICE, paymentId, 1, occurredAt, null, payload));
        assertThat(count("published_at IS NOT NULL AND attempt_count = 0 AND last_error IS NULL AND failed_at IS NULL")).isEqualTo(1);
    }

    @Test
    @DisplayName("토픽은 EventTopics에 적은 파티션 수로 만들어진다")
    void createsTopicsWithAgreedPartitions() {
        savePayment(paymentId);

        relay.relay();

        try (KafkaConsumer<String, String> consumer = consumer()) {
            assertThat(consumer.partitionsFor(EventTopics.PAYMENT)).hasSize(EventTopics.PARTITIONS);
            assertThat(consumer.partitionsFor(EventTopics.ENTITLEMENT)).hasSize(EventTopics.PARTITIONS);
        }
    }

    @Test
    @DisplayName("키가 같은 이벤트는 저장한 순서대로 나간다")
    void sendsInStoredOrder() {
        List<String> saved = new ArrayList<>();
        saved.add(savePayment(paymentId));
        for (int i = 0; i < 20; i++) {
            savePayment(TestIds.next());
            saved.add(saveRefund(paymentId));
        }

        relay.relay();

        assertThat(sentEventIds(paymentId)).isEqualTo(saved);
    }

    @Test
    @DisplayName("롤백된 트랜잭션에서 저장한 이벤트는 나가지 않는다")
    void doesNotSendRolledBackEvent() {
        transaction.executeWithoutResult(status -> {
            savePayment(paymentId);
            status.setRollbackOnly();
        });
        savePayment(otherPaymentId);

        relay.relay();

        assertThat(sentEventIds(paymentId)).isEmpty();
        assertThat(sentEventIds(otherPaymentId)).hasSize(1);
    }

    @Test
    @DisplayName("Kafka가 멈추면 첫 이벤트에 실패를 남기고 그 차례를 끝낸다. 돌아오면 남은 이벤트가 순서대로 나간다")
    void resumesAfterKafkaStops() {
        savePayment(otherPaymentId);
        relay.relay();      // 연결한 뒤에 멈춘 경우를 본다
        List<String> saved = List.of(savePayment(paymentId), saveRefund(paymentId), saveRefund(paymentId));

        kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
        try {
            relay.relay();
            relay.relay();
        } finally {
            kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec();
        }

        assertThat(count("published_at IS NULL AND failed_at IS NULL")).isEqualTo(3);
        assertThat(count("event_id = '" + saved.getFirst() + "' AND attempt_count = 2 AND last_error LIKE '%TimeoutException%'")).isEqualTo(1);
        assertThat(count("published_at IS NULL AND attempt_count = 0")).isEqualTo(2);

        relayUntilAllSent();
        // 멈추기 직전에 보낸 것이 뒤늦게 들어가 같은 이벤트가 두 번 있을 수 있다. 받는 쪽처럼 eventId로 거르고 본다
        assertThat(new LinkedHashSet<>(sentEventIds(paymentId))).containsExactlyElementsOf(saved);
    }

    @Test
    @DisplayName("너무 큰 이벤트는 실패로 표시한다. 키가 같은 뒤의 이벤트만 기다리고, failed_at을 비우면 순서대로 다시 나간다")
    void waitsBehindTooLargeEvent() {
        OutboxEvent large = save(EventType.PAYMENT_CONFIRMED, paymentId, 1, paymentId, jsonMapper.writeValueAsString(payment(paymentId, 50)));
        String waiting = saveRefund(paymentId);
        savePayment(otherPaymentId);
        saveEntitlement(paymentId);     // 키의 숫자는 같지만 토픽이 다르다

        relay.relay();
        relay.relay();

        assertThat(count("failed_at IS NOT NULL AND published_at IS NULL AND attempt_count = 1 AND last_error LIKE '%RecordTooLargeException%'")).isEqualTo(1);
        assertThat(sentEventIds(paymentId)).isEmpty();
        assertThat(sentEventIds(otherPaymentId)).hasSize(1);
        assertThat(read(EventTopics.ENTITLEMENT, paymentId)).hasSize(1);

        jdbcTemplate.update("UPDATE outbox_event SET payload = ?::jsonb, failed_at = NULL WHERE id = ?",
                jsonMapper.writeValueAsString(payment(paymentId, 1)), large.getId());
        relay.relay();

        assertThat(sentEventIds(paymentId)).containsExactly(large.getEventId().toString(), waiting);
    }

    @Test
    @DisplayName("메시지로 바꿀 수 없는 이벤트도 실패로 표시하고 다른 이벤트를 보낸다")
    void marksUnreadableEventFailed() {
        save(EventType.PAYMENT_CONFIRMED, paymentId, 1, paymentId, "{\"paymentId\": \"숫자가 아님\"}");      // JSON을 읽을 수 없다
        Long emptyPaymentId = TestIds.next();
        save(EventType.PAYMENT_CONFIRMED, emptyPaymentId, 1, emptyPaymentId, "{}");                        // 필수값이 없다
        savePayment(otherPaymentId);

        relay.relay();

        assertThat(count("failed_at IS NOT NULL AND last_error IS NOT NULL")).isEqualTo(2);
        assertThat(sentEventIds(otherPaymentId)).hasSize(1);
    }

    @Test
    @DisplayName("기다리는 이벤트가 한 번에 읽는 수보다 많아도 그 뒤의 다른 이벤트가 나간다")
    void readsPastWaitingEvents() {
        save(EventType.PAYMENT_CONFIRMED, paymentId, 1, paymentId, "{}");
        transaction.executeWithoutResult(status -> IntStream.range(0, 250).forEach(i -> saveRefund(paymentId)));
        savePayment(otherPaymentId);

        relay.relay();

        assertThat(sentEventIds(otherPaymentId)).hasSize(1);
        assertThat(count("published_at IS NULL")).isEqualTo(251);
    }

    @Test
    @DisplayName("여러 서버가 함께 보내도 이벤트마다 한 번씩, 키마다 저장한 순서대로 나간다")
    void keepsOrderWithManyServers() {
        List<Long> payments = Stream.generate(TestIds::next).limit(5).toList();
        Map<Long, List<String>> saved = new HashMap<>();
        payments.forEach(id -> saved.put(id, new ArrayList<>(List.of(savePayment(id)))));
        for (int i = 0; i < 40; i++)
            payments.forEach(id -> saved.get(id).add(saveRefund(id)));

        CompletableFuture<?>[] servers = Stream.generate(() -> CompletableFuture.runAsync(this::relayUntilAllSent)).limit(4).toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(servers).orTimeout(30, TimeUnit.SECONDS).join();

        payments.forEach(id -> assertThat(sentEventIds(id)).isEqualTo(saved.get(id)));
    }

    @Test
    @DisplayName("한 서버가 잠금을 가진 동안 다른 서버는 기다리지 않고 보내지 않는다. 작업이 실패해도 잠금이 풀린다")
    void onlyOneServerRuns() throws Exception {
        CountDownLatch acquired = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> first = CompletableFuture.runAsync(() -> lock.runIfAcquired(() -> {
            acquired.countDown();
            await(release);
            throw new IllegalStateException("작업 실패");
        }));
        assertThat(acquired.await(10, TimeUnit.SECONDS)).isTrue();
        savePayment(paymentId);

        relay.relay();
        assertThat(count("published_at IS NULL")).isEqualTo(1);

        release.countDown();
        assertThatThrownBy(first::join).hasRootCauseMessage("작업 실패");
        relay.relay();
        assertThat(count("published_at IS NULL")).isZero();
    }

    @Test
    @DisplayName("잠금을 가진 서버의 DB 연결이 끊기면 다른 서버가 이어서 보낸다")
    void releasesLockWhenConnectionDies() throws Exception {
        CountDownLatch acquired = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger connection = new AtomicInteger();
        CompletableFuture<Void> dead = CompletableFuture.runAsync(() -> lock.runIfAcquired(() -> {
            connection.set(jdbcTemplate.queryForObject("SELECT pg_backend_pid()", Integer.class));
            acquired.countDown();
            await(release);
        }));
        assertThat(acquired.await(10, TimeUnit.SECONDS)).isTrue();
        savePayment(paymentId);

        jdbcTemplate.queryForObject("SELECT pg_terminate_backend(?)", Boolean.class, connection.get());
        relayUntilAllSent();

        assertThat(sentEventIds(paymentId)).hasSize(1);
        release.countDown();
        assertThatThrownBy(dead::join).isNotNull();
    }

    private String savePayment(Long id) {
        return save(EventType.PAYMENT_CONFIRMED, id, 1, id, jsonMapper.writeValueAsString(payment(id, 1))).getEventId().toString();
    }

    // 그 결제의 환불 하나. 키는 결제의 식별자다
    private String saveRefund(Long id) {
        Long refundId = TestIds.next();
        String payload = "{\"refundId\": %d, \"paymentId\": %d, \"orderItemId\": %d}".formatted(refundId, id, TestIds.next());
        return save(EventType.REFUND_COMPLETED, refundId, 1, id, payload).getEventId().toString();
    }

    private void saveEntitlement(Long id) {
        String payload = "{\"rentalEntitlementId\": %d, \"memberId\": 1, \"unitId\": 2, \"startsAt\": \"%s\", \"endsAt\": \"%s\"}"
                .formatted(id, occurredAt, occurredAt.plusSeconds(259_200));
        save(EventType.ENTITLEMENT_GRANTED, id, 1, id, payload);
    }

    private OutboxEvent save(EventType type, Long aggregateId, long sequence, Long key, String payload) {
        OutboxEvent event = OutboxEvent.create(type, aggregateId, sequence, key, payload, occurredAt);
        outboxEvents.save(event);
        return event;
    }

    private PaymentConfirmed payment(Long id, int items) {
        return new PaymentConfirmed(id, occurredAt, LongStream.rangeClosed(1, items)
                .mapToObj(n -> new PaymentConfirmed.Item(n, 7L, new BigDecimal("700")))
                .toList());
    }

    private void relayUntilAllSent() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (count("published_at IS NULL") > 0) {
            assertThat(System.nanoTime()).as("20초 안에 모두 보내야 함").isLessThan(deadline);
            relay.relay();
        }
    }

    private int count(String condition) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM outbox_event WHERE " + condition, Integer.class);
    }

    private List<String> sentEventIds(Long key) {
        return read(EventTopics.PAYMENT, key).stream()
                .map(record -> jsonMapper.readTree(record.value()).get("eventId").asString())
                .toList();
    }

    // 토픽을 처음부터 끝까지 읽어 그 키의 메시지만 고른다
    private List<ConsumerRecord<String, String>> read(String topic, Long key) {
        try (KafkaConsumer<String, String> consumer = consumer()) {
            List<TopicPartition> partitions = consumer.partitionsFor(topic).stream()
                    .map((PartitionInfo info) -> new TopicPartition(topic, info.partition()))
                    .toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            Map<TopicPartition, Long> ends = consumer.endOffsets(partitions);
            List<ConsumerRecord<String, String>> found = new ArrayList<>();
            while (partitions.stream().anyMatch(partition -> consumer.position(partition) < ends.get(partition)))
                consumer.poll(Duration.ofMillis(200)).forEach(record -> {
                    if (record.key().equals(key.toString()))
                        found.add(record);
                });
            return found;
        }
    }

    private KafkaConsumer<String, String> consumer() {
        return new KafkaConsumer<>(Map.of("bootstrap.servers", kafka.getBootstrapServers()), new StringDeserializer(), new StringDeserializer());
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(20, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
