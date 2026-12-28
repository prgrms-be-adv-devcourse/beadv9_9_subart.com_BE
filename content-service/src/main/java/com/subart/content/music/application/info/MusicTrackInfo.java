package com.subart.content.music.application.info;

import com.subart.content.music.domain.AiDisclosure;
import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicTrack;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 트랙을 만들거나 고친 결과.
public record MusicTrackInfo(
    UUID id,
    UUID ownerCreatorId,
    UUID primaryArtistId,
    String title,
    String isrc,
    String language,
    String genreCode,
    String lyrics,
    boolean inst,
    boolean explicit,
    AiDisclosure aiDisclosure,
    MusicPublicationStatus status,
    UUID currentAudioVersionId,
    UUID currentPriceVersionId,
    Instant publishedAt,
    long revision,
    Instant createdAt,
    Instant updatedAt,
    List<MusicTrackCreditInfo> credits
) {

    public static MusicTrackInfo from(MusicTrack track) {
        return new MusicTrackInfo(
            track.getId(),
            track.getOwnerCreatorId(),
            track.getPrimaryArtistId(),
            track.getTitle(),
            track.getIsrc() == null ? null : track.getIsrc().getValue(),
            track.getLanguage(),
            track.getGenre() == null ? null : track.getGenre().getValue(),
            track.getLyrics(),
            track.isInst(),
            track.isExplicit(),
            track.getAiDisclosure(),
            track.getStatus(),
            track.getCurrentAudioVersionId(),
            track.getCurrentPriceVersionId(),
            track.getPublishedAt(),
            track.getRevision(),
            track.getCreatedAt(),
            track.getUpdatedAt(),
            track.getCredits().stream().map(MusicTrackCreditInfo::from).toList()
        );
    }
}
