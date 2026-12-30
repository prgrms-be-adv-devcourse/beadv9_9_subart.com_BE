package com.subart.order.domain.entitlement;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RentalEntitlementTest {

    private final UUID orderItemId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID unitId = UUID.randomUUID();
    private final Instant paidAt = Instant.parse("2026-12-28T08:00:00Z");
    private final Instant endsAt = Instant.parse("2026-12-31T08:00:00Z");

    @Test
    @DisplayName("대여는 결제 확정 시각에 시작하고 주문 항목의 끝나는 시각에 끝난다")
    void startsWhenPaid() {
        RentalEntitlement entitlement = RentalEntitlement.create(orderItemId, memberId, unitId, paidAt, endsAt);

        assertEquals(paidAt, entitlement.getStartsAt());
        assertEquals(endsAt, entitlement.getEndsAt());
    }

    @Test
    @DisplayName("새 이용권은 식별자가 있고, 읽거나 회수한 기록이 없고, 이벤트 순번은 1이다")
    void createsNewEntitlement() {
        RentalEntitlement entitlement = RentalEntitlement.create(orderItemId, memberId, unitId, paidAt, endsAt);

        assertNotNull(entitlement.getId());
        assertTrue(entitlement.isNew());
        assertEquals(orderItemId, entitlement.getOrderItemId());
        assertEquals(memberId, entitlement.getMemberId());
        assertEquals(unitId, entitlement.getUnitId());
        assertNull(entitlement.getFirstReadAt());
        assertNull(entitlement.getRevokedAt());
        assertEquals(1, entitlement.getEventSequence());
    }

    @Test
    @DisplayName("시작 시각이나 끝나는 시각이 없으면 만들 수 없다")
    void rejectsMissingPeriod() {
        assertThrows(IllegalArgumentException.class,
                () -> RentalEntitlement.create(orderItemId, memberId, unitId, null, endsAt));
        assertThrows(IllegalArgumentException.class,
                () -> RentalEntitlement.create(orderItemId, memberId, unitId, paidAt, null));
    }

    @Test
    @DisplayName("끝나는 시각이 시작 시각과 같거나 앞서면 만들 수 없다")
    void rejectsPeriodWithoutLength() {
        assertThrows(IllegalArgumentException.class,
                () -> RentalEntitlement.create(orderItemId, memberId, unitId, paidAt, paidAt));
        assertThrows(IllegalArgumentException.class,
                () -> RentalEntitlement.create(orderItemId, memberId, unitId, paidAt, paidAt.minusSeconds(1)));
    }
}
