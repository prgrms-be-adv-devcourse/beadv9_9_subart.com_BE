package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicTrackCredit;

import java.util.UUID;

// 트랙 크레딧 한 줄.
public record MusicTrackCreditInfo(
    UUID id,
    MusicCreditRole role,
    String displayName,
    UUID artistId,  // 플랫폼 아티스트일 때만 있다
    short sortOrder
) {

    public static MusicTrackCreditInfo from(MusicTrackCredit credit) {
        return new MusicTrackCreditInfo(
            credit.getId(),
            credit.getRole(),
            credit.getDisplayName(),
            credit.getArtistId(),
            credit.getSortOrder()
        );
    }
}
