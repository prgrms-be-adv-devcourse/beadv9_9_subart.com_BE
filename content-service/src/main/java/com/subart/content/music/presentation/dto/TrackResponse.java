package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicTrackInfo;
import com.subart.content.music.application.view.MusicTrackView;
import com.subart.content.music.domain.AiDisclosure;
import com.subart.content.music.domain.MusicPublicationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 트랙 응답(F-M04, F-M08).
@Schema(description = "트랙")
public record TrackResponse(
    @Schema(description = "트랙 식별자") UUID id,
    @Schema(description = "대표 아티스트") UUID primaryArtistId,
    @Schema(description = "제목") String title,
    @Schema(description = "국제 표준 녹음 코드") String isrc,
    @Schema(description = "가사 언어") String language,
    @Schema(description = "대표 장르 코드") String genreCode,
    @Schema(description = "가사") String lyrics,
    @Schema(description = "연주곡이면 true") boolean inst,
    @Schema(description = "청소년 유해 표시") boolean explicit,
    @Schema(description = "AI 창작물 표시") AiDisclosure aiDisclosure,
    @Schema(description = "게시 상태") MusicPublicationStatus status,
    @Schema(description = "처음 공개된 시각") Instant publishedAt,
    @Schema(description = "크레딧 목록") List<TrackCreditResponse> credits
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
            view.credits().stream().map(TrackCreditResponse::from).toList()
        );
    }
}
