package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.info.MusicTrackInfo;
import com.subart.content.music.application.view.MusicTrackView;
import com.subart.content.music.domain.MusicPublicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 트랙 응답(F-M04, F-M08).
@Schema(description = "트랙")
public record TrackResponse(
    @Schema(description = "트랙 식별자", example = "0193f2a5-3b4c-7d5e-8f60-718293a4b5c6") UUID id,
    @Schema(description = "대표 아티스트의 식별자", example = "0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d") UUID primaryArtistId,
    @Schema(description = "제목", example = "첫차") String title,
    @Schema(description = "국제 표준 녹음 코드. 하이픈 없이 준다. 없으면 null", example = "KRA402600001", nullable = true) String isrc,
    @Schema(description = "가사 언어. 없으면 null", example = "ko", nullable = true) String language,
    @Schema(description = "대표 장르 코드. 없으면 null", example = "folk", nullable = true) String genreCode,
    @Schema(description = "가사. 없으면 null", example = "새벽 네 시의 정류장", nullable = true) String lyrics,
    @Schema(description = "연주곡이면 true", example = "false") boolean inst,
    @Schema(description = "청소년 유해 표시", example = "false") boolean explicit,
    @Schema(description = "AI 창작물 표시", example = "NOT_DECLARED") AiDisclosure aiDisclosure,
    @Schema(description = "게시 상태", example = "DRAFT") MusicPublicationStatus status,
    @Schema(description = "처음 공개된 시각. 공개 전이면 null", example = "2026-12-28T01:00:00Z", nullable = true) Instant publishedAt,
    @Schema(description = "현재 가격. 아직 정하지 않았으면 null") TrackCurrentPriceResponse price,
    @Schema(description = "크레딧 목록. 표기 순서대로 준다. 없으면 빈 배열") List<TrackCreditResponse> credits
) {

    public static TrackResponse from(MusicTrackInfo info) {
        return new TrackResponse(
            info.id(),
            info.primaryArtistId(),
            info.title(),
            info.isrc(),
            info.language(),
            info.genreCode(),
            info.lyrics(),
            info.inst(),
            info.explicit(),
            info.aiDisclosure(),
            info.status(),
            info.publishedAt(),
            TrackCurrentPriceResponse.from(info.price()),
            info.credits().stream().map(TrackCreditResponse::from).toList()
        );
    }

    public static TrackResponse from(MusicTrackView view) {
        return new TrackResponse(
            view.id(),
            view.primaryArtistId(),
            view.title(),
            view.isrc(),
            view.language(),
            view.genreCode(),
            view.lyrics(),
            view.inst(),
            view.explicit(),
            view.aiDisclosure(),
            view.status(),
            view.publishedAt(),
            TrackCurrentPriceResponse.from(view.price()),
            view.credits().stream().map(TrackCreditResponse::from).toList()
        );
    }
}
