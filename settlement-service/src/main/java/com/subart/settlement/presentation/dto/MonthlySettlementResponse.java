package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.MonthlySettlementInfo;
import com.subart.settlement.domain.MonthlySettlementStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// 월 정산서 한 건의 응답
@Schema(description = "월 정산서")
public record MonthlySettlementResponse(
    @Schema(description = "정산서 식별자") UUID id,
    @Schema(description = "창작자 식별자") Long creatorId,
    @Schema(description = "정산 기간 시작일(포함)", example = "2026-11-01") LocalDate periodStartDate,
    @Schema(description = "정산 기간 종료일(미포함)", example = "2026-12-01") LocalDate periodEndDateExclusive,
    @Schema(description = "지급 예정일", example = "2026-12-15") LocalDate scheduledPayoutDate,
    @Schema(description = "정산금. 항목 창작자 몫의 합계", example = "1600.00") BigDecimal totalAmount,
    @Schema(description = "편입된 배분 수", example = "2") int itemCount,
    @Schema(description = "정산서 상태") MonthlySettlementStatus status
) {

    public static MonthlySettlementResponse from(MonthlySettlementInfo info) {
        return new MonthlySettlementResponse(
            info.id(), info.creatorId(), info.periodStartDate(), info.periodEndDateExclusive(),
            info.scheduledPayoutDate(), info.totalAmount(), info.itemCount(), info.status());
    }
}
