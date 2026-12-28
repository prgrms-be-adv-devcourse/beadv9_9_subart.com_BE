package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.RefundResult;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// 환불 결과가 나왔을 때 주문·결제 도메인이 보내는 요청
@Schema(description = "환불 결과")
public record ReleaseRefundHoldRequest(
    @Schema(description = "보류를 요청할 때 보낸 주문 항목") @NotNull UUID orderItemId,
    @Schema(description = "보류를 요청할 때 보낸 환불 식별자") @NotNull UUID refundId,
    @Schema(description = "환불 결과. `SUCCEEDED`면 배분이 무효(`VOID`)가 되고, `FAILED`면 다시 정산 대상(`CALCULATED`)이 된다") @NotNull RefundResult refundResult
) {
}
