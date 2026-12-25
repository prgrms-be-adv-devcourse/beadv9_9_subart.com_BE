package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicPlaybackGrant;
import com.subart.content.music.domain.MusicPlaybackScope;

import java.time.Instant;
import java.util.UUID;

// 재생 허가를 발급한 결과.
public record MusicPlaybackGrantInfo(
    UUID id,
    UUID userId,
    UUID trackId,
    UUID audioVersionId,
    MusicPlaybackScope scope,
    String resourcePath,
    Instant expiresAt,
    Instant issuedAt
) {

    public static MusicPlaybackGrantInfo from(MusicPlaybackGrant grant) {
        return new MusicPlaybackGrantInfo(
            grant.getId(),
            grant.getUserId(),
            grant.getTrackId(),
            grant.getAudioVersionId(),
            grant.getScope(),
            grant.getResource().getPath(),
            grant.getResource().getExpiresAt(),
            grant.getIssuedAt()
        );
    }
}
