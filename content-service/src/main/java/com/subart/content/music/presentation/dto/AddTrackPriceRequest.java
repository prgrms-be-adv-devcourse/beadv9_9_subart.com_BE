package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.AddTrackPriceCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

// 트랙 가격 버전 추가 요청(F-M06).
@Schema(description = "트랙 가격 추가 요청")
public record AddTrackPriceRequest(
    @Schema(description = "소장 가격(원)") @NotNull BigDecimal amount
) {

    public AddTrackPriceCommand toCommand(UUID trackId, UUID creatorId) {
        return new AddTrackPriceCommand(trackId, creatorId, amount);
    }
}
