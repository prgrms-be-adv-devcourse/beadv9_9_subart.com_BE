package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.AddTrackPriceCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙 가격 버전 추가 요청(F-M06).
@Schema(description = "트랙 가격 추가 요청")
public record AddTrackPriceRequest(
    @Schema(description = "소장 가격(원)") @NotNull BigDecimal amount,
    @Schema(description = "시행 시각. 보내지 않으면 바로 시행한다") Instant effectiveAt
) {

    public AddTrackPriceCommand toCommand(UUID trackId, UUID creatorId) {
        return new AddTrackPriceCommand(trackId, creatorId, amount, effectiveAt);
    }
}
