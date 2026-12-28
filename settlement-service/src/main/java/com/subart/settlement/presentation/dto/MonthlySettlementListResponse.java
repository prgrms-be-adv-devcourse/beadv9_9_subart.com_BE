package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.MonthlySettlementInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.YearMonth;
import java.util.List;

// 한 번의 실행이 처리한 월 정산서 목록
@Schema(description = "이번 실행이 처리한 월 정산서")
public record MonthlySettlementListResponse(
    @Schema(description = "정산한 달", type = "string", example = "2026-11") YearMonth period,
    @Schema(description = "이번 실행이 처리한 정산서 수", example = "1") int count,
    @Schema(description = "이번 실행이 처리한 정산서. 손대지 않은 정산서는 들어 있지 않다") List<MonthlySettlementResponse> settlements
) {

    public static MonthlySettlementListResponse of(YearMonth period, List<MonthlySettlementInfo> infos) {
        return new MonthlySettlementListResponse(period, infos.size(),
            infos.stream().map(MonthlySettlementResponse::from).toList());
    }
}
