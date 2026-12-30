package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicGenre;

import java.time.Instant;

// 장르를 등록하거나 고친 결과.
public record MusicGenreInfo(
    Long id,
    String code,
    String displayName,
    short sortOrder,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {

    public static MusicGenreInfo from(MusicGenre genre) {
        return new MusicGenreInfo(
            genre.getId(),
            genre.getCode(),
            genre.getDisplayName(),
            genre.getSortOrder(),
            genre.isActive(),
            genre.getCreatedAt(),
            genre.getUpdatedAt()
        );
    }
}
