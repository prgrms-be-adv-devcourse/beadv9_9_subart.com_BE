package com.subart.settlement.application;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.RevenueSourceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 배분 한 건의 내용. 엔터티를 presentation으로 넘기지 않으려고 값만 옮긴다
public record AllocationInfo(
    UUID id,
    Long orderItemId,
    Long creatorId,
    RevenueSourceType revenueSourceType,
    BigDecimal basisAmount,
    int creatorRateBps,
    BigDecimal creatorAmount,
    BigDecimal platformAmount,
    AllocationStatus status,
    Instant recognizedAt,
    Instant calculatedAt
) {

    public static AllocationInfo from(Allocation allocation) {
        return new AllocationInfo(
            allocation.getId(),
            allocation.getOrderItemId(),
            allocation.getCreatorId(),
            allocation.getRevenueSourceType(),
            allocation.getBasisAmount(),
            allocation.getCreatorRateBps(),
            allocation.getCreatorAmount(),
            allocation.getPlatformAmount(),
            allocation.getStatus(),
            allocation.getRecognizedAt(),
            allocation.getCalculatedAt());
    }
}
