package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.application.view.MusicTrackPriceView;
import com.subart.content.music.domain.Currency;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙 응답에 들어가는 현재 가격. 아직 정하지 않았으면 이 객체 대신 null이 나간다.
@Schema(description = "트랙의 현재 가격")
public record TrackCurrentPriceResponse(
    @Schema(description = "가격 버전 식별자. 주문은 금액과 함께 이 값을 가져간다", example = "0193f2b1-1a2b-7c3d-8e4f-5a6b7c8d9e0f") UUID id,
    @Schema(description = "소장 가격", example = "1000.00") BigDecimal amount,
    @Schema(description = "통화", example = "KRW") Currency currency,
    @Schema(description = "시행 시각", example = "2026-12-28T01:00:00.123456Z") Instant effectiveAt
) {

    public static TrackCurrentPriceResponse from(MusicTrackPriceInfo info) {
        return info == null ? null : new TrackCurrentPriceResponse(info.id(), info.amount(), info.currency(), info.effectiveAt());
    }

    public static TrackCurrentPriceResponse from(MusicTrackPriceView view) {
        return view == null ? null : new TrackCurrentPriceResponse(view.id(), view.amount(), view.currency(), view.effectiveAt());
    }
}
