package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicGenreCode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 아티스트를 만들거나 고친 결과.
public record MusicArtistInfo(
    UUID id,
    UUID ownerCreatorId,  // 수익 귀속 창작자. user-service creators.id
    String name,
    String bio,
    String profileImageKey,
    List<String> genreCodes,
    Instant createdAt,
    Instant updatedAt
) {

    public static MusicArtistInfo from(MusicArtist artist) {
        return new MusicArtistInfo(
            artist.getId(),
            artist.getOwnerCreatorId(),
            artist.getName(),
            artist.getBio(),
            artist.getProfileImageKey(),
            artist.getGenres().stream().map(MusicGenreCode::getValue).sorted().toList(),  // 저장할 때 순서를 두지 않으므로 코드 순서로 맞춘다
            artist.getCreatedAt(),
            artist.getUpdatedAt()
        );
    }
}
