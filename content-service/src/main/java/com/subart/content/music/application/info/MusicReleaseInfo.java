package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicRelease;
import com.subart.content.music.domain.MusicReleaseType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 릴리스를 만들거나 고친 결과.
public record MusicReleaseInfo(
    UUID id,
    UUID artistId,
    UUID ownerCreatorId,
    String title,
    MusicReleaseType releaseType,
    String genreCode,
    String description,
    String coverObjectKey,
    String coverChecksumSha256,
    boolean explicit,
    MusicPublicationStatus status,
    Instant releaseAt,
    Instant publishedAt,
    long revision,  // 트랙리스트를 고칠 때 돌려보내는 값
    Instant createdAt,
    Instant updatedAt,
    List<MusicReleaseTrackInfo> tracks
) {

    public static MusicReleaseInfo from(MusicRelease release) {
        return new MusicReleaseInfo(
            release.getId(),
            release.getArtistId(),
            release.getOwnerCreatorId(),
            release.getTitle(),
            release.getReleaseType(),
            release.getGenre() == null ? null : release.getGenre().getValue(),
            release.getDescription(),
            release.getCover() == null ? null : release.getCover().getObjectKey(),
            release.getCover() == null ? null : release.getCover().getChecksumSha256(),
            release.isExplicit(),
            release.getStatus(),
            release.getReleaseAt(),
            release.getPublishedAt(),
            release.getRevision(),
            release.getCreatedAt(),
            release.getUpdatedAt(),
            release.getTracks().stream().map(MusicReleaseTrackInfo::from).toList()
        );
    }
}
