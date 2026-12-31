package com.subart.common.event;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventMessageTest {

    private static final UUID EVENT_ID = UUID.fromString("6f0f6d0e-3f0a-4b57-9d0e-2f1c8a7b5e11");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-30T09:00:02Z");

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    // 받는 서비스가 읽는 형식이다. 이 테스트가 깨지면 기대값을 고치기 전에 받는 서비스와 맞춘다
    @Test
    @DisplayName("환불 요청이 정한 JSON으로 나간다")
    void serializesToAgreedJson() {
        EventMessage<RefundStatusChanged> message = EventMessage.of(EventType.REFUND_REQUESTED, EVENT_ID,
                ServiceName.ORDER_SERVICE, 71L, 1, OCCURRED_AT, null, new RefundStatusChanged(71L, 501L, 901L, 77L));

        String expected = """
                {
                  "eventId": "6f0f6d0e-3f0a-4b57-9d0e-2f1c8a7b5e11",
                  "eventType": "REFUND_REQUESTED",
                  "source": "ORDER_SERVICE",
                  "aggregateType": "REFUND",
                  "aggregateId": 71,
                  "sequence": 1,
                  "occurredAt": "2026-12-30T09:00:02Z",
                  "correlationId": null,
                  "payload": { "refundId": 71, "paymentId": 501, "orderItemId": 901, "creatorId": 77 }
                }
                """;

        assertEquals(expected.replaceAll("\\s", ""), jsonMapper.writeValueAsString(message));
    }

    // 주문이 만드는 메시지 전체와 정산이 읽는 방법을 함께 본다. 결제 확정의 항목은 최상위가 아니라 payload 안에 있다
    @Test
    @DisplayName("결제 확정이 정한 JSON으로 나가고, 받는 쪽이 payload를 읽으면 보낸 값과 같다")
    void paymentConfirmedGoesInPayload() {
        PaymentConfirmed sent = new PaymentConfirmed(501L, Instant.parse("2026-12-30T01:00:00Z"),
                List.of(new PaymentConfirmed.Item(901L, 77L, new BigDecimal("500.00"))));

        String json = jsonMapper.writeValueAsString(EventMessage.of(EventType.PAYMENT_CONFIRMED, EVENT_ID,
                ServiceName.ORDER_SERVICE, 501L, 1, OCCURRED_AT, null, sent));

        String expected = """
                {
                  "eventId": "6f0f6d0e-3f0a-4b57-9d0e-2f1c8a7b5e11",
                  "eventType": "PAYMENT_CONFIRMED",
                  "source": "ORDER_SERVICE",
                  "aggregateType": "PAYMENT",
                  "aggregateId": 501,
                  "sequence": 1,
                  "occurredAt": "2026-12-30T09:00:02Z",
                  "correlationId": null,
                  "payload": {
                    "paymentId": 501,
                    "approvedAt": "2026-12-30T01:00:00Z",
                    "items": [ { "orderItemId": 901, "creatorId": 77, "price": 500.00 } ]
                  }
                }
                """;
        assertEquals(expected.replaceAll("\\s", ""), json);

        EventMessage<JsonNode> received = jsonMapper.readValue(json, new TypeReference<>() { });
        assertEquals(sent, jsonMapper.treeToValue(received.payload(), PaymentConfirmed.class));
    }

    @Test
    @DisplayName("환불 이벤트는 creatorId가 없어도 만들고 읽는다")
    void acceptsRefundWithoutCreatorId() {
        String payload = """
                { "refundId": 71, "paymentId": 501, "orderItemId": 901 }
                """;

        assertEquals(new RefundStatusChanged(71L, 501L, 901L, null), jsonMapper.readValue(payload, RefundStatusChanged.class));
    }

    @Test
    @DisplayName("모르는 종류나 모르는 필드가 와도 읽는다. 보내는 쪽이 먼저 배포될 수 있다")
    void readsUnknownTypeAndField() {
        String json = """
                {
                  "eventId": "6f0f6d0e-3f0a-4b57-9d0e-2f1c8a7b5e11", "eventType": "NOVEL_UNIT_PUBLISHED",
                  "source": "CONTENT_SERVICE", "aggregateType": "NOVEL_UNIT", "aggregateId": 101, "sequence": 4, "occurredAt": "2026-12-30T09:00:02Z",
                  "newField": 1, "payload": { "unitId": 101, "anotherField": 2 }
                }
                """;

        EventMessage<JsonNode> message = jsonMapper.readValue(json, new TypeReference<>() { });

        assertTrue(EventType.find(message.eventType()).isEmpty());
        assertEquals(new NovelUnitStatusChanged(101L), jsonMapper.treeToValue(message.payload(), NovelUnitStatusChanged.class));
    }

    @Test
    @DisplayName("이벤트 번호가 없거나, 순번이 1보다 작거나, 종류와 본문이 맞지 않으면 만들 수 없다")
    void rejectsInvalidMessages() {
        NovelUnitStatusChanged payload = new NovelUnitStatusChanged(101L);

        assertThrows(IllegalArgumentException.class, () -> EventMessage.of(EventType.NOVEL_UNIT_HIDDEN, null,
                ServiceName.CONTENT_SERVICE, 101L, 1, OCCURRED_AT, null, payload));
        assertThrows(IllegalArgumentException.class, () -> EventMessage.of(EventType.NOVEL_UNIT_HIDDEN, EVENT_ID,
                ServiceName.CONTENT_SERVICE, 101L, 0, OCCURRED_AT, null, payload));
        assertThrows(IllegalArgumentException.class, () -> EventMessage.of(EventType.REFUND_REQUESTED, EVENT_ID,
                ServiceName.ORDER_SERVICE, 71L, 1, OCCURRED_AT, null, payload));
    }
}
