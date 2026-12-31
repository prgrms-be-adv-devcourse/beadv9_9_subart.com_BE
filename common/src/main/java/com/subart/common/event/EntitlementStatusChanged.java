package com.subart.common.event;

// 이용권을 회수했거나 되돌렸다. 시각은 EventMessage의 occurredAt이다
public record EntitlementStatusChanged(Long rentalEntitlementId) {

    public EntitlementStatusChanged {
        if (rentalEntitlementId == null)
            throw new IllegalArgumentException("이용권은 비울 수 없음");
    }
}
