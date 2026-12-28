package com.subart.settlement.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.YearMonth;

// 정산할 달을 고르는 요청
@Schema(description = "정산할 달")
public record SettlementPeriodRequest(
    @Schema(description = "정산할 달(yyyy-MM). 한국 시각으로 그 달 1일 00:00부터 다음 달 1일 00:00 전까지다",
        type = "string", example = "2026-11")
    @NotNull YearMonth period
) {
}
