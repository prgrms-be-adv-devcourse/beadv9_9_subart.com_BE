package com.subart.settlement.application;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.PayoutHold;

import java.time.Instant;
import java.util.UUID;

// 환불 보류 한 건과 그 보류가 멈춘 배분의 지금 상태
public record RefundHoldInfo(
    UUID holdId,
    UUID allocationId,
    Long creatorId,
    AllocationStatus allocationStatus,
    boolean active,
    Instant releasedAt
) {

    public static RefundHoldInfo of(PayoutHold hold, Allocation allocation) {
        return new RefundHoldInfo(
            hold.getId(), allocation.getId(), allocation.getCreatorId(),
            allocation.getStatus(), hold.isActive(), hold.getReleasedAt());
    }
}
