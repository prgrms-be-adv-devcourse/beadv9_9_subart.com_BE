package com.subart.order.domain.outbox;

import com.subart.common.event.AggregateType;
import com.subart.common.event.EventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OutboxEventTest {

    private final Instant occurredAt = Instant.parse("2026-12-30T01:00:00Z");

    @Test
    @DisplayName("새 이벤트는 보낸 기록과 실패한 기록이 없고, 대상의 종류는 이벤트의 종류를 따른다")
    void createsUnpublishedEvent() {
        OutboxEvent event = OutboxEvent.create(EventType.REFUND_REQUESTED, 31L, 1, 501L, "{}", occurredAt);

        assertEquals(AggregateType.REFUND, event.getAggregateType());
        assertEquals(31L, event.getAggregateId());
        assertEquals(501L, event.getMessageKey());
        assertEquals(occurredAt, event.getOccurredAt());
        assertEquals(0, event.getAttemptCount());
        assertNull(event.getPublishedAt());
        assertNull(event.getFailedAt());
        assertNull(event.getLastError());
    }

    @Test
    @DisplayName("이벤트마다 번호가 다르다")
    void hasOwnEventId() {
        assertNotEquals(create(1).getEventId(), create(1).getEventId());
    }

    @Test
    @DisplayName("순번은 1부터 받는다. 0이면 만들 수 없다")
    void rejectsSequenceBelowOne() {
        assertEquals(1, create(1).getAggregateSeq());
        assertEquals(2, create(2).getAggregateSeq());
        assertThrows(IllegalArgumentException.class, () -> create(0));
    }

    @Test
    @DisplayName("종류, 대상, Kafka 키, 본문, 발생 시각이 하나라도 없으면 만들 수 없다")
    void rejectsMissingValues() {
        EventType type = EventType.PAYMENT_CONFIRMED;
        assertThrows(IllegalArgumentException.class, () -> OutboxEvent.create(null, 501L, 1, 501L, "{}", occurredAt));
        assertThrows(IllegalArgumentException.class, () -> OutboxEvent.create(type, null, 1, 501L, "{}", occurredAt));
        assertThrows(IllegalArgumentException.class, () -> OutboxEvent.create(type, 501L, 1, null, "{}", occurredAt));
        assertThrows(IllegalArgumentException.class, () -> OutboxEvent.create(type, 501L, 1, 501L, null, occurredAt));
        assertThrows(IllegalArgumentException.class, () -> OutboxEvent.create(type, 501L, 1, 501L, "{}", null));
    }

    private OutboxEvent create(long sequence) {
        return OutboxEvent.create(EventType.PAYMENT_CONFIRMED, 501L, sequence, 501L, "{}", occurredAt);
    }
}
