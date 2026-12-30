package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicTrackCredit;

// 트랙 크레딧 조회 결과.
public record MusicTrackCreditView(
    MusicCreditRole role,
    String displayName,
    Long artistId
) {

    public static MusicTrackCreditView from(MusicTrackCredit credit) {
        return new MusicTrackCreditView(
            credit.getRole(),
            credit.getDisplayName(),
            credit.getArtistId()
        );
    }
}
