package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicReleaseTrack;

import java.util.UUID;

// 릴리스 수록곡 한 줄.
public record MusicReleaseTrackInfo(
    short discNo,
    short trackNo,
    UUID trackId
) {

    public static MusicReleaseTrackInfo from(MusicReleaseTrack entry) {
        return new MusicReleaseTrackInfo(
            entry.getId().getNumber().getDiscNo(),
            entry.getId().getNumber().getTrackNo(),
            entry.getTrackId()
        );
    }
}
