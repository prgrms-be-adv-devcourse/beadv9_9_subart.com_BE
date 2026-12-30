package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicGenre;

// 장르 조회 결과. 선택 목록에 쓴다.
public record MusicGenreView(
    Long id,
    String code,
    String displayName,
    short sortOrder
) {

    public static MusicGenreView from(MusicGenre genre) {
        return new MusicGenreView(
            genre.getId(),
            genre.getCode(),
            genre.getDisplayName(),
            genre.getSortOrder()
        );
    }
}
