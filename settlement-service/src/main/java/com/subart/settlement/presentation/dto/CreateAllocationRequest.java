package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.domain.RevenueSourceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 배분 생성 요청. 주문·결제 쪽이 매출이 확정됐을 때 보낸다
// 형식이 틀리면 컨트롤러의 @Valid가 400(VALIDATION_FAILED)으로 거절한다
@Schema(description = "배분 생성 요청")
public record CreateAllocationRequest(
    @Schema(description = "주문 항목 식별자. order-service의 주문 항목 id", example = "0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e01")
    @NotNull UUID orderItemId,

    @Schema(description = "배분받을 창작자 식별자. user-service의 창작자 id", example = "0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77")
    @NotNull UUID creatorId,

    @Schema(description = "매출 유형. 유형이 창작자 배분 비율을 정한다", example = "RENTAL_SALE")
    @NotNull RevenueSourceType revenueSourceType,

    @Schema(description = "배분 기준액(원). 0보다 크고 소수 둘째 자리까지", example = "1000")
    @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal basisAmount,   // numeric(19,2)에 들어가는 범위

    // 주문·결제와 맞춘 이름이다. 요청과 응답은 approvedAt, 정산 안(엔터티·테이블)에서는 매출 인식 시각(recognizedAt)이다
    @Schema(description = "결제 승인 시각. 정산은 이 값을 매출 인식 시각으로 삼아 어느 달 정산에 넣을지 판단한다", example = "2026-12-15T01:00:00Z")
    @NotNull Instant approvedAt
) {

    public CreateAllocationCommand toCommand() {
        return new CreateAllocationCommand(orderItemId, creatorId, revenueSourceType, basisAmount, approvedAt);
    }
}
