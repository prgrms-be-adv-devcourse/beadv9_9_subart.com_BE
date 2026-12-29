package com.subart.content.music.application.view;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicTrack;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// 트랙 조회 결과.
public record MusicTrackView(
    UUID id,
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
    Instant publishedAt,
    MusicTrackPriceView price,  // 현재 가격. 아직 정하지 않았으면 null
    List<MusicTrackCreditView> credits
) {

    public static MusicTrackView from(MusicTrack track) {
        return new MusicTrackView(
            track.getId(),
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
            track.getPublishedAt(),
            track.currentPrice().map(MusicTrackPriceView::from).orElse(null),
            track.getCredits().stream().map(MusicTrackCreditView::from).toList()
        );
    }
}
