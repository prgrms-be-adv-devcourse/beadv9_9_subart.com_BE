package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicTrackCredit;

import java.util.UUID;

// 트랙 크레딧 조회 결과.
public record MusicTrackCreditView(
    MusicCreditRole role,
    String displayName,
    UUID artistId
) {

    public static MusicTrackCreditView from(MusicTrackCredit credit) {
        return new MusicTrackCreditView(
            credit.getRole(),
            credit.getDisplayName(),
            credit.getArtistId()
        );
    }
}
