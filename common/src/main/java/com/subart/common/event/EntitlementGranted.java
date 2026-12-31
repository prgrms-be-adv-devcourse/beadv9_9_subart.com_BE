package com.subart.common.event;

import java.time.Instant;

// 대여 이용권이 생겼다
public record EntitlementGranted(Long rentalEntitlementId, Long memberId, Long unitId, Instant startsAt, Instant endsAt) {

    public EntitlementGranted {
        if (rentalEntitlementId == null || memberId == null || unitId == null || startsAt == null || endsAt == null)
            throw new IllegalArgumentException("이용권, 회원, 회차, 시작 시각, 끝나는 시각은 비울 수 없음");
    }
}
