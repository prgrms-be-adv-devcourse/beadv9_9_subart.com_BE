package com.subart.content.novel.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 회원 43이 회차 9002를 대여한 이용권 8001의 열람 자격
class NovelReadingEligibilityTest {

    private static final Instant PAID_AT = Instant.parse("2026-12-31T06:00:00Z");
    private static final Instant ENDS_AT = Instant.parse("2027-01-03T06:00:00Z");
    private static final Instant REVOKED_AT = Instant.parse("2026-12-31T07:00:00Z");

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
}
