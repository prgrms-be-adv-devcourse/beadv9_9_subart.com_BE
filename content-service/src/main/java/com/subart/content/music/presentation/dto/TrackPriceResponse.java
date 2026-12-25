package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.domain.Currency;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙 가격 버전 응답(F-M06).
@Schema(description = "트랙 가격")
public record TrackPriceResponse(
    @Schema(description = "가격 버전 식별자") UUID id,
    @Schema(description = "트랙") UUID trackId,
    @Schema(description = "소장 가격") BigDecimal amount,
    @Schema(description = "통화") Currency currency,
    @Schema(description = "시행 시각") Instant effectiveAt
) {

    public static TrackPriceResponse from(MusicTrackPriceInfo info) {
        return new TrackPriceResponse(
            info.id(),
            info.trackId(),
            info.amount(),
            info.currency(),
            info.effectiveAt()
        );
    }
}
