package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicReleaseTrack;

import java.util.UUID;

// 릴리스 수록곡 조회 결과.
public record MusicReleaseTrackView(
    short discNo,
    short trackNo,
    UUID trackId
) {

    public static MusicReleaseTrackView from(MusicReleaseTrack entry) {
        return new MusicReleaseTrackView(
            entry.getId().getNumber().getDiscNo(),
            entry.getId().getNumber().getTrackNo(),
            entry.getTrackId()
        );
    }
}
