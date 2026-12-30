package com.subart.settlement.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

// 환불 요청이 들어왔을 때 주문·결제 도메인이 보내는 보류 요청
@Schema(description = "환불 보류 요청")
public record CreateRefundHoldRequest(
    @Schema(description = "환불하려는 주문 항목. 이 주문 항목의 배분이 보류된다") @NotNull UUID orderItemId,
    @Schema(description = "그 주문 항목의 결제") @NotNull UUID paymentId,
    @Schema(description = "환불 식별자. 같은 환불인지 이 값으로 가린다") @NotNull UUID refundId,
    @Schema(description = "환불 요청이 일어난 시각. 같은 환불에서 이미 반영한 것보다 늦지 않으면 반영하지 않는다", example = "2026-12-15T01:00:00Z") @NotNull Instant occurredAt
) {
}
