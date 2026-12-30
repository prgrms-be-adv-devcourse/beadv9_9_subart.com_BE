package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicGenreInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// 장르 등록·수정 응답(F-M19, 관리자).
@Schema(description = "장르(관리자)")
public record GenreAdminResponse(
    @Schema(description = "장르 식별자", example = "3") Long id,
    @Schema(description = "장르 코드") String code,
    @Schema(description = "화면에 보이는 이름") String name,
    @Schema(description = "표시 순서. 작은 값이 먼저") short sortOrder,
    @Schema(description = "새로 고를 수 있는지") boolean active,
    @Schema(description = "등록 시각") Instant createdAt,
    @Schema(description = "마지막 수정 시각") Instant updatedAt
) {

    public static GenreAdminResponse from(MusicGenreInfo info) {
        return new GenreAdminResponse(
            info.id(),
            info.code(),
            info.displayName(),
            info.sortOrder(),
            info.active(),
            info.createdAt(),
            info.updatedAt()
        );
    }
}
