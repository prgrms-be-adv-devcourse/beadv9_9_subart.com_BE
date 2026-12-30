package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.PayoutInfo;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.PayoutRequestStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

// 정산서 한 건의 지급 처리 결과
@Schema(description = "정산서 한 건의 지급 처리 결과")
public record PayoutResponse(
    @Schema(description = "정산서 식별자") UUID settlementId,
    @Schema(description = "창작자 식별자") Long creatorId,
    @Schema(description = "지급 금액. 정산서의 정산금", example = "1600.00") BigDecimal amount,
    @Schema(description = "처리 뒤 정산서 상태. 지급이 끝나면 `PAID`, 실패했거나 결과를 모르면 `PROCESSING`") MonthlySettlementStatus settlementStatus,
    @Schema(description = "지급 요청 식별자. 0원 정산서는 지급 요청이 없어 null", nullable = true) UUID payoutRequestId,
    @Schema(description = "지급 요청 상태. 0원 정산서는 null", nullable = true) PayoutRequestStatus payoutRequestStatus,
    @Schema(description = "지급사 이체 ID. 이체가 성공했을 때만 있다", nullable = true) String providerTransferId
) {

    public static PayoutResponse from(PayoutInfo info) {
        return new PayoutResponse(
            info.settlementId(), info.creatorId(), info.amount(), info.settlementStatus(),
            info.payoutRequestId(), info.payoutRequestStatus(), info.providerTransferId());
    }
}
