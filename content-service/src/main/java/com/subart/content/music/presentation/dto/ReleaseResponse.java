package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicReleaseInfo;
import com.subart.content.music.application.view.MusicReleaseView;
import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicReleaseType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 릴리스 응답(F-M02, F-M08).
@Schema(description = "릴리스")
public record ReleaseResponse(
    @Schema(description = "릴리스 식별자") UUID id,
    @Schema(description = "대표 아티스트") UUID artistId,
    @Schema(description = "제목") String title,
    @Schema(description = "릴리스 유형") MusicReleaseType releaseType,
    @Schema(description = "대표 장르 코드") String genreCode,
    @Schema(description = "소개글") String description,
    @Schema(description = "커버 아트 객체 키") String coverObjectKey,
    @Schema(description = "릴리스 자체의 청소년 유해 표시") boolean explicit,
    @Schema(description = "게시 상태") MusicPublicationStatus status,
    @Schema(description = "발매 일시") Instant releaseAt,
    @Schema(description = "실제 공개 시각") Instant publishedAt,
    @Schema(description = "트랙리스트를 고칠 때 돌려보내는 값") long revision,
    @Schema(description = "트랙리스트") List<ReleaseTrackResponse> tracks
) {

    public static ReleaseResponse from(MusicReleaseInfo info) {
        return new ReleaseResponse(
            info.id(),
            info.artistId(),
            info.title(),
            info.releaseType(),
            info.genreCode(),
            info.description(),
            info.coverObjectKey(),
            info.explicit(),
            info.status(),
            info.releaseAt(),
            info.publishedAt(),
            info.revision(),
            info.tracks().stream().map(ReleaseTrackResponse::from).toList()
        );
    }

    public static ReleaseResponse from(MusicReleaseView view) {
        return new ReleaseResponse(
            view.id(),
            view.artistId(),
            view.title(),
            view.releaseType(),
            view.genreCode(),
            view.description(),
            view.coverObjectKey(),
            view.explicit(),
            view.status(),
            view.releaseAt(),
            view.publishedAt(),
            view.revision(),
            view.tracks().stream().map(ReleaseTrackResponse::from).toList()
        );
    }
}
