package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.view.MusicGenreView;
import io.swagger.v3.oas.annotations.media.Schema;

// 장르 조회 응답(F-M19).
@Schema(description = "장르")
public record GenreResponse(
    @Schema(description = "장르 식별자. 아티스트와 트랙은 이 값으로 장르를 고른다", example = "3") Long id,
    @Schema(description = "장르 코드", example = "folk") String code,
    @Schema(description = "화면에 보이는 이름") String name,
    @Schema(description = "표시 순서. 작은 값이 먼저") short sortOrder
) {

    public static GenreResponse from(MusicGenreView view) {
        return new GenreResponse(
            view.id(),
            view.code(),
            view.displayName(),
            view.sortOrder()
        );
    }
}
