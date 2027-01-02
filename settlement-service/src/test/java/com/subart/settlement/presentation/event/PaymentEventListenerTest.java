package com.subart.settlement.presentation.event;

import com.subart.settlement.TestIds;
import org.apache.kafka.common.TopicPartition;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 주문이 보내는 JSON을 실제 Kafka에 넣고, 실제 PostgreSQL에 배분이 어떻게 남는지 본다. Docker가 떠 있어야 한다.
@Testcontainers
@SpringBootTest(properties = {
    "spring.cloud.config.enabled=false",
    "eureka.client.enabled=false",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.kafka.admin.auto-create=true",
    "spring.kafka.listener.auto-startup=true"
})
class PaymentEventListenerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    private final Long paymentId = TestIds.random();
    private final Long refundId = TestIds.random();
    private final Long firstItemId = TestIds.random();
    private final Long secondItemId = TestIds.random();

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("결제 확정을 받으면 회차마다 배분이 하나씩 생긴다. 같은 메시지가 두 번 와도 그대로다")
    void createsAllocationPerItemOnce() {
        send(paymentConfirmed("1000.00"));
        send(paymentConfirmed("1000.00"));
        send(refund("REFUND_REQUESTED", "2026-12-30T02:00:00Z"));       // 앞의 둘을 다 읽었는지 알려고 뒤에 하나를 더 보낸다

        waitForStatus("HELD", firstItemId);
        waitForStatus("CALCULATED", secondItemId);
        assertEquals(2, jdbcTemplate.queryForObject(
            "SELECT count(*) FROM allocation WHERE order_item_id IN (?, ?)", Long.class, firstItemId, secondItemId));
        assertEquals(new BigDecimal("800.00"), jdbcTemplate.queryForObject(
            "SELECT creator_amount FROM allocation WHERE order_item_id = ?", BigDecimal.class, firstItemId));
    }

    @Test
    @DisplayName("환불이 끝나면 그 회차의 배분만 VOID가 된다")
    void voidsRefundedItem() {
        send(paymentConfirmed("1000.00"));
        send(refund("REFUND_REQUESTED", "2026-12-30T02:00:00Z"));
        send(refund("REFUND_COMPLETED", "2026-12-30T02:00:05Z"));

        waitForStatus("VOID", firstItemId);
        assertEquals("CALCULATED", status(secondItemId));
    }

    @Test
    @DisplayName("환불이 거절되면 배분이 다시 정산 대상이 된다")
    void releasesRejectedRefund() {
        send(paymentConfirmed("1000.00"));
        send(refund("REFUND_REQUESTED", "2026-12-30T02:00:00Z"));
        waitForStatus("HELD", firstItemId);

        send(refund("REFUND_REJECTED", "2026-12-30T02:00:05Z"));

        waitForStatus("CALCULATED", firstItemId);
    }

    @Test
    @DisplayName("환불 완료가 결제 확정보다 먼저 와도 버리지 않고 다시 시도해 마지막에는 VOID가 된다")
    void retriesRefundThatArrivedFirst() {
        send(refund("REFUND_COMPLETED", "2026-12-30T02:00:05Z"));
        send(paymentConfirmed("1000.00"));

        waitForStatus("VOID", firstItemId);
        waitForStatus("CALCULATED", secondItemId);
    }

    @Test
    @DisplayName("다시 해도 처리할 수 없는 메시지는 바로 .dlt로 가고, 뒤의 메시지는 계속 처리한다")
    void sendsRejectedMessageToDeadLetterTopic() {
        send("JSON이 아닌 메시지");
        send(paymentConfirmed("1000.00"));
        send(paymentConfirmed("2000.00"));      // 같은 주문 항목이 다른 금액으로 왔다
        send(refund("REFUND_REQUESTED", "2026-12-30T02:00:00Z"));

        waitForStatus("HELD", firstItemId);
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertEquals(2, deadLetters().size()));
        assertTrue(deadLetters().contains("JSON이 아닌 메시지"));
        assertTrue(deadLetters().contains(paymentConfirmed("2000.00")));
    }

    @Test
    @DisplayName("모르는 종류의 이벤트는 넘어간다")
    void skipsUnknownType() {
        send(refund("REFUND_REOPENED", "2026-12-30T01:30:00Z"));
        send(paymentConfirmed("1000.00"));

        waitForStatus("CALCULATED", firstItemId);
        assertTrue(deadLetters().isEmpty());
    }

    private void send(String json) {
        kafkaTemplate.send("order.payment", paymentId.toString(), json).join();
    }

    private void waitForStatus(String expected, Long orderItemId) {
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertEquals(expected, status(orderItemId)));
    }

    private String status(Long orderItemId) {
        List<String> found = jdbcTemplate.queryForList("SELECT status FROM allocation WHERE order_item_id = ?", String.class, orderItemId);
        return found.isEmpty() ? null : found.get(0);
    }

    // 이 테스트의 결제로 보낸 메시지 가운데 .dlt에 남은 것
    private List<String> deadLetters() {
        try (var consumer = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null)) {
            consumer.assign(consumer.partitionsFor("order.payment.dlt").stream()
                .map(partition -> new TopicPartition(partition.topic(), partition.partition())).toList());
            consumer.seekToBeginning(consumer.assignment());
            List<String> found = new ArrayList<>();
            consumer.poll(Duration.ofSeconds(1)).forEach(record -> {
                if (paymentId.toString().equals(record.key())) {
                    found.add(record.value());
                }
            });
            return found;
        }
    }

    // 주문이 보내는 모양 그대로다. 본문은 #161에서 맞춘 JSON이다
    private String paymentConfirmed(String firstPrice) {
        return """
            {"eventId":"0b6f7f4e-6c1e-4d38-9d0b-3c1c7a5f2a01","eventType":"PAYMENT_CONFIRMED","source":"ORDER_SERVICE",
             "aggregateType":"PAYMENT","aggregateId":%1$d,"sequence":1,"occurredAt":"2026-12-30T01:00:00Z","correlationId":null,
             "payload":{"paymentId":%1$d,"approvedAt":"2026-12-30T01:00:00Z","items":[
               {"orderItemId":%2$d,"creatorId":77,"price":%4$s},
               {"orderItemId":%3$d,"creatorId":78,"price":500.00}]}}
            """.formatted(paymentId, firstItemId, secondItemId, firstPrice);
    }

    // creatorId는 없을 수 있다. 배분은 orderItemId로 찾는다
    private String refund(String eventType, String occurredAt) {
        return """
            {"eventId":"0b6f7f4e-6c1e-4d38-9d0b-3c1c7a5f2a02","eventType":"%s","source":"ORDER_SERVICE",
             "aggregateType":"REFUND","aggregateId":%d,"sequence":1,"occurredAt":"%s","correlationId":null,
             "payload":{"refundId":%2$d,"paymentId":%d,"orderItemId":%d}}
            """.formatted(eventType, refundId, occurredAt, paymentId, firstItemId);
    }
}
