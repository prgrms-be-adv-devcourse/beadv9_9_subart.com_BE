package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicReleaseTrack;

// 릴리스 수록곡 한 줄.
public record MusicReleaseTrackInfo(
    short discNo,
    short trackNo,
    Long trackId
) {

    public static MusicReleaseTrackInfo from(MusicReleaseTrack entry) {
        return new MusicReleaseTrackInfo(
            entry.getId().getNumber().getDiscNo(),
            entry.getId().getNumber().getTrackNo(),
            entry.getTrackId()
        );
    }
}
