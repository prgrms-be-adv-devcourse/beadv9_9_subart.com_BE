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
    @Schema(description = "가격 버전 식별자", example = "0193f2b1-1a2b-7c3d-8e4f-5a6b7c8d9e0f") UUID id,
    @Schema(description = "트랙 식별자", example = "0193f2a5-3b4c-7d5e-8f60-718293a4b5c6") UUID trackId,
    @Schema(description = "소장 가격", example = "1000.00") BigDecimal amount,
    @Schema(description = "통화", example = "KRW") Currency currency,
    @Schema(description = "시행 시각. 요청을 처리한 시각이다", example = "2026-12-28T01:00:00.123456Z") Instant effectiveAt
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
