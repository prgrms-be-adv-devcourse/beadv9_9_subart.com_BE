package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.AddTrackPriceCommand;
import com.subart.content.music.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

// 트랙 가격 추가 요청(F-M06). 1원 단위인지는 Money가 본다.
@Schema(description = "트랙 가격 추가 요청")
public record AddTrackPriceRequest(
    @Schema(description = "소장 가격(원). 100원 이상 1,000,000원 이하, 1원 단위", example = "1000")
    @NotNull @Min(Money.MIN_TRACK_PRICE) @Max(Money.MAX_TRACK_PRICE) BigDecimal amount
) {

    public AddTrackPriceCommand toCommand(UUID trackId, UUID creatorId) {
        return new AddTrackPriceCommand(trackId, creatorId, amount);
    }
}
