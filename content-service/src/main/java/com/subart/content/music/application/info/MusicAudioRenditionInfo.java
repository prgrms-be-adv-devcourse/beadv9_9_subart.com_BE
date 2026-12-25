package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicAudioRendition;
import com.subart.content.music.domain.MusicRenditionKind;

import java.time.Instant;
import java.util.UUID;

// 변환된 재생본 한 개.
public record MusicAudioRenditionInfo(
    UUID id,
    UUID audioVersionId,
    MusicRenditionKind kind,
    String codec,
    int bitrateKbps,
    String manifestObjectKey,
    String pathPrefix,
    boolean encrypted,
    String keyObjectKey,
    int segmentDurationMs,
    long totalBytes,
    Instant createdAt
) {

    public static MusicAudioRenditionInfo from(MusicAudioRendition rendition) {
        return new MusicAudioRenditionInfo(
            rendition.getId(),
            rendition.getAudioVersion().getId(),
            rendition.getKind(),
            rendition.getCodec(),
            rendition.getBitrateKbps(),
            rendition.getManifestObjectKey(),
            rendition.getPathPrefix(),
            rendition.isEncrypted(),
            rendition.getKeyObjectKey(),
            rendition.getSegmentDurationMs(),
            rendition.getTotalBytes(),
            rendition.getCreatedAt()
        );
    }
}
