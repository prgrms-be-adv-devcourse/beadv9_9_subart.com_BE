package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.RefundResult;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

// 환불 결과가 나왔을 때 주문·결제 도메인이 보내는 요청
@Schema(description = "환불 결과")
public record ReleaseRefundHoldRequest(
    @Schema(description = "환불한 주문 항목. 보류를 요청했으면 그때 보낸 값") @NotNull Long orderItemId,
    @Schema(description = "그 주문 항목의 결제. 보류 요청 없이 온 환불 성공이면 이 값으로 보류 기록을 남긴다") @NotNull Long paymentId,
    @Schema(description = "환불 식별자. 보류를 요청했으면 그때 보낸 값") @NotNull Long refundId,
    @Schema(description = "환불 결과. `SUCCEEDED`면 배분이 무효(`VOID`)가 되고, `FAILED`면 다시 정산 대상(`CALCULATED`)이 된다") @NotNull RefundResult refundResult,
    @Schema(description = "환불 결과가 나온 시각. 같은 환불에서 이미 반영한 것보다 늦지 않으면 반영하지 않는다", example = "2026-12-15T01:05:00Z") @NotNull Instant occurredAt
) {
}
