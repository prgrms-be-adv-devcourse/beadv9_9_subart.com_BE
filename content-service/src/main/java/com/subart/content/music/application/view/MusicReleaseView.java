package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicRelease;
import com.subart.content.music.domain.MusicReleaseType;

import java.time.Instant;
import java.util.List;

// 릴리스 조회 결과.
public record MusicReleaseView(
    Long id,
    Long artistId,
    String title,
    MusicReleaseType releaseType,
    Long genreId,
    String description,
    String coverObjectKey,
    boolean explicit,
    MusicPublicationStatus status,
    Instant releaseAt,
    Instant publishedAt,
    long revision,
    List<MusicReleaseTrackView> tracks
) {

    public static MusicReleaseView from(MusicRelease release) {
        return new MusicReleaseView(
            release.getId(),
            release.getArtistId(),
            release.getTitle(),
            release.getReleaseType(),
            release.getGenreId(),
            release.getDescription(),
            release.getCover() == null ? null : release.getCover().getObjectKey(),
            release.isExplicit(),
            release.getStatus(),
            release.getReleaseAt(),
            release.getPublishedAt(),
            release.getRevision(),
            release.getTracks().stream().map(MusicReleaseTrackView::from).toList()
        );
    }
}
