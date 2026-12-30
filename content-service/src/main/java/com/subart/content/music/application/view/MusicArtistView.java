package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicArtist;

import java.util.List;
import java.util.UUID;

// 아티스트 조회 결과.
public record MusicArtistView(
    UUID id,
    String name,
    String bio,
    String profileImageKey,
    List<Long> genreIds
) {

    public static MusicArtistView from(MusicArtist artist) {
        return new MusicArtistView(
            artist.getId(),
            artist.getName(),
            artist.getBio(),
            artist.getProfileImageKey(),
            artist.getGenreIds().stream().sorted().toList()  // 저장할 때 순서를 두지 않으므로 id 순서로 맞춘다
        );
    }
}
