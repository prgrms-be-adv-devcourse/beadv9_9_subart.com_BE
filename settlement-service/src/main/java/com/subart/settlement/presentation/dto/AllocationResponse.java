package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.AllocationInfo;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.RevenueSourceType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 배분 한 건의 응답
@Schema(description = "배분")
public record AllocationResponse(
    @Schema(description = "배분 식별자") UUID id,
    @Schema(description = "주문 항목 식별자") Long orderItemId,
    @Schema(description = "창작자 식별자") Long creatorId,
    @Schema(description = "매출 유형") RevenueSourceType revenueSourceType,
    @Schema(description = "배분 기준액", example = "1000.00") BigDecimal basisAmount,
    @Schema(description = "창작자 비율(bps). 8000은 80%", example = "8000") int creatorRateBps,
    @Schema(description = "창작자 몫. 기준액 × 비율을 원 단위로 반올림", example = "800.00") BigDecimal creatorAmount,
    @Schema(description = "플랫폼 몫. 기준액 - 창작자 몫", example = "200.00") BigDecimal platformAmount,
    @Schema(description = "배분 상태") AllocationStatus status,
    @Schema(description = "결제 승인 시각. 요청으로 받은 값이고, 정산은 이 값을 매출 인식 시각으로 쓴다") Instant approvedAt,
    @Schema(description = "배분 계산 시각") Instant calculatedAt
) {

    public static AllocationResponse from(AllocationInfo info) {
        return new AllocationResponse(
            info.id(), info.orderItemId(), info.creatorId(), info.revenueSourceType(),
            info.basisAmount(), info.creatorRateBps(), info.creatorAmount(), info.platformAmount(),
            info.status(), info.recognizedAt(), info.calculatedAt());
    }
}
