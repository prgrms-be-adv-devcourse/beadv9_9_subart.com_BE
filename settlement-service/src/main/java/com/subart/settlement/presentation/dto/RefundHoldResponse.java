package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.RefundHoldInfo;
import com.subart.settlement.domain.AllocationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

// 주문 항목 한 건에 걸린 환불 보류. 주문 항목 하나에 창작자가 한 명이라 보류도 하나다
@Schema(description = "주문 항목 한 건의 환불 보류와 그 보류가 멈춘 배분")
public record RefundHoldResponse(
    @Schema(description = "주문 항목") UUID orderItemId,
    @Schema(description = "환불 식별자") UUID refundId,
    @Schema(description = "보류 식별자") UUID holdId,
    @Schema(description = "보류한 배분") UUID allocationId,
    @Schema(description = "배분의 창작자") UUID creatorId,
    @Schema(description = "배분의 지금 상태. 보류 중이면 `HELD`, 환불 성공 뒤 `VOID`, 환불 실패 뒤 `BATCHED`(정산서에 들어 있던 배분) 또는 `CALCULATED`") AllocationStatus allocationStatus,
    @Schema(description = "보류 중이면 true") boolean active,
    @Schema(description = "보류를 푼 시각. 보류 중이면 null", nullable = true) Instant releasedAt
) {

    public static RefundHoldResponse of(UUID orderItemId, UUID refundId, RefundHoldInfo info) {
        return new RefundHoldResponse(orderItemId, refundId,
            info.holdId(), info.allocationId(), info.creatorId(), info.allocationStatus(), info.active(), info.releasedAt());
    }
}
