package com.subart.content.novel.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 회원 43이 회차 9002를 대여한 이용권 8001의 열람 자격
class NovelReadingEligibilityTest {

    private static final Instant PAID_AT = Instant.parse("2026-12-31T06:00:00Z");
    private static final Instant ENDS_AT = Instant.parse("2027-01-03T06:00:00Z");
    private static final Instant REVOKED_AT = Instant.parse("2026-12-31T07:00:00Z");
    private static final Instant FIRST_READ_AT = Instant.parse("2026-12-31T08:00:00Z");
    private static final Instant SECOND_READ_AT = Instant.parse("2027-01-01T08:00:00Z");
    private static final Instant JUST_BEFORE_START = Instant.parse("2026-12-31T05:59:59Z");
    private static final Instant JUST_BEFORE_END = Instant.parse("2027-01-03T05:59:59Z");

    private final NovelReadingEligibility eligibility = NovelReadingEligibility.grant(8001L, 43L, 9002L, PAID_AT, PAID_AT, ENDS_AT, 1);

    @Test
    @DisplayName("이용권이 생기면 바로 읽을 수 있는 상태이고 대여 기간은 받은 값 그대로다")
    void startsActive() {
        assertEquals(NovelEligibilityStatus.ACTIVE, eligibility.getStatus());
        assertEquals(PAID_AT, eligibility.getStartsAt());
        assertEquals(ENDS_AT, eligibility.getEndsAt());
    }

    @Test
    @DisplayName("대여 기간의 끝이 시작보다 늦지 않으면 만들지 못한다")
    void rejectsEmptyPeriod() {
        assertThrows(IllegalArgumentException.class, () ->
            NovelReadingEligibility.grant(8001L, 43L, 9002L, PAID_AT, PAID_AT, PAID_AT, 1));
    }

    @Test
    @DisplayName("회수하면 REVOKED가 되고 회수한 시각이 남는다")
    void revokes() {
        assertTrue(eligibility.revoke(REVOKED_AT, 2));

        assertEquals(NovelEligibilityStatus.REVOKED, eligibility.getStatus());
        assertEquals(REVOKED_AT, eligibility.getRevokedAt());
    }

    @Test
    @DisplayName("이미 반영한 순번의 회수는 반영하지 않는다")
    void ignoresStaleRevoke() {
        assertFalse(eligibility.revoke(REVOKED_AT, 1));

        assertEquals(NovelEligibilityStatus.ACTIVE, eligibility.getStatus());
    }

    @Test
    @DisplayName("이용권이 되돌아온 것을 반영한 뒤에는 그보다 앞선 순번의 회수를 반영하지 않는다")
    void ignoresRevokeOlderThanRestore() {
        assertTrue(eligibility.restore(3));

        assertFalse(eligibility.revoke(REVOKED_AT, 2));
        assertEquals(NovelEligibilityStatus.ACTIVE, eligibility.getStatus());
    }

    @Test
    @DisplayName("회수한 자격은 되살리지 않는다")
    void doesNotRestoreRevoked() {
        eligibility.revoke(REVOKED_AT, 2);

        assertFalse(eligibility.restore(3));
        assertEquals(NovelEligibilityStatus.REVOKED, eligibility.getStatus());
    }

    // ---- 본문을 보내도 되는지

    @Test
    @DisplayName("대여 기간이 시작하는 시각부터 끝나기 전까지 읽을 수 있다. 시작 전과 끝나는 시각부터는 읽을 수 없다")
    void isReadableOnlyWithinPeriod() {
        assertFalse(eligibility.isReadableAt(JUST_BEFORE_START));
        assertTrue(eligibility.isReadableAt(PAID_AT));
        assertTrue(eligibility.isReadableAt(JUST_BEFORE_END));
        assertFalse(eligibility.isReadableAt(ENDS_AT));
    }

    @Test
    @DisplayName("회수한 자격은 대여 기간이 남아 있어도 읽을 수 없다")
    void isNotReadableAfterRevoke() {
        eligibility.revoke(REVOKED_AT, 2);

        assertFalse(eligibility.isReadableAt(FIRST_READ_AT));
        assertFalse(eligibility.isSuspendedAt(FIRST_READ_AT));
    }

    @Test
    @DisplayName("시작하는 시각 전에는 아직 시작하지 않은 자격이다")
    void isNotStartedBeforePeriodStarts() {
        assertTrue(eligibility.isNotStartedAt(JUST_BEFORE_START));
        assertFalse(eligibility.isNotStartedAt(PAID_AT));
    }

    @Test
    @DisplayName("끝나는 시각부터 대여 기간이 끝난 자격이다")
    void isExpiredFromEndOfPeriod() {
        assertFalse(eligibility.isExpiredAt(JUST_BEFORE_END));
        assertTrue(eligibility.isExpiredAt(ENDS_AT));
    }

    @Test
    @DisplayName("회수한 자격은 기간이 지나도 끝난 자격으로 보지 않는다")
    void revokedIsNotExpired() {
        eligibility.revoke(REVOKED_AT, 2);

        assertFalse(eligibility.isExpiredAt(ENDS_AT));
    }

    // ---- 본문을 처음 보낸 시각

    @Test
    @DisplayName("본문을 보내기 전에는 처음 보낸 시각이 없다")
    void startsWithoutFirstDelivery() {
        assertNull(eligibility.getFirstDeliveredAt());
        assertFalse(eligibility.isDelivered());
    }

    @Test
    @DisplayName("본문을 처음 보낸 시각은 다시 보내도 바뀌지 않는다")
    void keepsFirstDeliveryTime() {
        eligibility.recordDelivery(FIRST_READ_AT);
        eligibility.recordDelivery(SECOND_READ_AT);

        assertEquals(FIRST_READ_AT, eligibility.getFirstDeliveredAt());
        assertTrue(eligibility.isDelivered());
    }

    @Test
    @DisplayName("대여 기간이 시작하기 전인 자격에는 보낸 시각을 적지 못한다")
    void rejectsDeliveryBeforePeriodStarts() {
        assertThrows(IllegalStateException.class, () -> eligibility.recordDelivery(JUST_BEFORE_START));

        assertNull(eligibility.getFirstDeliveredAt());
    }

    @Test
    @DisplayName("대여 기간이 끝난 자격에는 보낸 시각을 적지 못한다")
    void rejectsDeliveryAfterPeriodEnds() {
        assertThrows(IllegalStateException.class, () -> eligibility.recordDelivery(ENDS_AT));

        assertNull(eligibility.getFirstDeliveredAt());
    }

    @Test
    @DisplayName("회수한 자격에는 보낸 시각을 적지 못한다")
    void rejectsDeliveryAfterRevoke() {
        eligibility.revoke(REVOKED_AT, 2);

        assertThrows(IllegalStateException.class, () -> eligibility.recordDelivery(FIRST_READ_AT));

        assertNull(eligibility.getFirstDeliveredAt());
    }
}
