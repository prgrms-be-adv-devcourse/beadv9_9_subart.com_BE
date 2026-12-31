package com.subart.content.novel.presentation.event;

import org.apache.kafka.common.TopicPartition;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// order-service가 보내는 JSON을 실제 Kafka에 넣고, 실제 PostgreSQL에 열람 자격이 어떻게 남는지 본다. Docker가 떠 있어야 한다.
// 테스트마다 이용권의 번호를 다르게 써서 앞 테스트가 남긴 메시지와 섞이지 않게 한다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.kafka.admin.auto-create=true",
        "spring.kafka.listener.auto-startup=true"
})
class EntitlementEventListenerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    private static final String GRANTED_EVENT = "00000000-0000-7000-8000-000000000001";
    private static final String REVOKED_EVENT = "00000000-0000-7000-8000-000000000002";
    private static final String RESTORED_EVENT = "00000000-0000-7000-8000-000000000003";

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 회차 9002: 창작자 7의 '달빛 여관' 2화. 700원, 작성 중. 자격을 만들 때는 회차의 상태를 보지 않는다
    @BeforeEach
    void insertUnit() {
        jdbcTemplate.update("delete from inbox_event");
        jdbcTemplate.update("insert into novel_series (id, owner_creator_id, title, genre_id, serialization_status, created_at, updated_at)"
            + " values (9001, 7, '달빛 여관', 1, 'ONGOING', now(), now()) on conflict do nothing");
        jdbcTemplate.update("insert into novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)"
            + " values (9001, 9001, 1, 1, now(), now()) on conflict do nothing");
        jdbcTemplate.update("insert into novel_unit (id, season_id, episode_no, title, rental_price_amount, status, created_at, updated_at)"
            + " values (9002, 9001, 2, '두 번째 밤', 700, 'DRAFT', now(), now()) on conflict do nothing");
    }

    @Test
    @DisplayName("이용권이 생기면 회원 43이 회차 9002를 72시간 읽을 수 있는 자격이 생긴다")
    void createsEligibility() {
        send(8001, granted(8001, 9002));

        waitForStatus("ACTIVE", 8001);
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and user_id = 43"
            + " and unit_id = 9002 and starts_at = '2026-12-31T06:00:00Z' and ends_at = '2027-01-03T06:00:00Z' and last_event_sequence = 1"));
        assertEquals(1, count("select count(*) from inbox_event where status = 'APPLIED' and event_type = 'ENTITLEMENT_GRANTED'"
            + " and source_service = 'ORDER_SERVICE' and aggregate_id = 8001 and payload ->> 'unitId' = '9002'"));
    }

    @Test
    @DisplayName("같은 메시지가 두 번 와도 자격과 받은 기록은 하나다")
    void appliesSameMessageOnce() {
        send(8002, granted(8002, 9002));
        send(8002, granted(8002, 9002));
        send(8002, changed("ENTITLEMENT_REVOKED", REVOKED_EVENT, 8002, 2));     // 앞의 둘을 다 읽었는지 알려고 뒤에 하나를 더 보낸다

        waitForStatus("REVOKED", 8002);
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8002"));
        assertEquals(1, count("select count(*) from inbox_event where event_type = 'ENTITLEMENT_GRANTED'"));
    }

    @Test
    @DisplayName("회수가 생성보다 먼저 와도 버리지 않고 다시 시도해 마지막에는 회수된다")
    void retriesRevokeThatArrivedFirst() {
        send(8003, changed("ENTITLEMENT_REVOKED", REVOKED_EVENT, 8003, 2));
        send(8003, granted(8003, 9002));

        waitForStatus("REVOKED", 8003);
    }

    @Test
    @DisplayName("회수한 뒤에 늦게 온 복원은 받은 기록만 남기고 반영하지 않는다")
    void ignoresRestoreAfterRevoke() {
        send(8004, granted(8004, 9002));
        send(8004, changed("ENTITLEMENT_REVOKED", REVOKED_EVENT, 8004, 3));
        send(8004, changed("ENTITLEMENT_RESTORED", RESTORED_EVENT, 8004, 2));

        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
            assertEquals(1, count("select count(*) from inbox_event where status = 'IGNORED' and event_type = 'ENTITLEMENT_RESTORED'")));
        assertEquals("REVOKED", status(8004));
    }

    @Test
    @DisplayName("읽을 수 없는 메시지는 바로 .dlt로 가고, 뒤의 메시지는 계속 처리한다")
    void sendsUnreadableMessageToDeadLetterTopic() {
        send(8005, "JSON이 아닌 메시지");
        send(8005, granted(8005, 9002));

        waitForStatus("ACTIVE", 8005);
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
            assertEquals(List.of("JSON이 아닌 메시지"), deadLetters(8005)));
    }

    @Test
    @DisplayName("모르는 종류의 이벤트는 넘어간다")
    void skipsUnknownType() {
        send(8006, changed("ENTITLEMENT_EXTENDED", RESTORED_EVENT, 8006, 1));
        send(8006, granted(8006, 9002));

        waitForStatus("ACTIVE", 8006);
        assertTrue(deadLetters(8006).isEmpty());
    }

    private void send(long entitlementId, String json) {
        kafkaTemplate.send("order.entitlement", String.valueOf(entitlementId), json).join();
    }

    private void waitForStatus(String expected, long entitlementId) {
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> assertEquals(expected, status(entitlementId)));
    }

    private String status(long entitlementId) {
        List<String> found = jdbcTemplate.queryForList(
            "select status from novel_reading_eligibility where rental_entitlement_id = ?", String.class, entitlementId);
        return found.isEmpty() ? null : found.get(0);
    }

    private int count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    // 이 이용권으로 보낸 메시지 가운데 .dlt에 남은 것
    private List<String> deadLetters(long entitlementId) {
        try (var consumer = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null)) {
            consumer.assign(consumer.partitionsFor("order.entitlement.dlt").stream()
                .map(partition -> new TopicPartition(partition.topic(), partition.partition())).toList());
            consumer.seekToBeginning(consumer.assignment());
            List<String> found = new ArrayList<>();
            consumer.poll(Duration.ofSeconds(1)).forEach(record -> {
                if (String.valueOf(entitlementId).equals(record.key())) {
                    found.add(record.value());
                }
            });
            return found;
        }
    }

    // order-service가 보내는 모양 그대로다. 이벤트의 번호는 이용권마다 달라야 해서 앞부분에 이용권의 번호를 넣는다
    private String granted(long entitlementId, long unitId) {
        return """
            {"eventId":"%s","eventType":"ENTITLEMENT_GRANTED","source":"ORDER_SERVICE",
             "aggregateType":"RENTAL_ENTITLEMENT","aggregateId":%d,"sequence":1,"occurredAt":"2026-12-31T06:00:00Z","correlationId":null,
             "payload":{"rentalEntitlementId":%2$d,"memberId":43,"unitId":%d,
               "startsAt":"2026-12-31T06:00:00Z","endsAt":"2027-01-03T06:00:00Z"}}
            """.formatted(eventId(GRANTED_EVENT, entitlementId), entitlementId, unitId);
    }

    private String changed(String eventType, String eventId, long entitlementId, long sequence) {
        return """
            {"eventId":"%s","eventType":"%s","source":"ORDER_SERVICE",
             "aggregateType":"RENTAL_ENTITLEMENT","aggregateId":%d,"sequence":%d,"occurredAt":"2026-12-31T07:00:00Z","correlationId":null,
             "payload":{"rentalEntitlementId":%3$d}}
            """.formatted(eventId(eventId, entitlementId), eventType, entitlementId, sequence);
    }

    private String eventId(String base, long entitlementId) {
        return "0000" + entitlementId + base.substring(8);
    }
}
