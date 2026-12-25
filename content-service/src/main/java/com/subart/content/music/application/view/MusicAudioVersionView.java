package com.subart.content.music.application.view;

import com.subart.content.music.domain.MusicAudioRejectionReason;
import com.subart.content.music.domain.MusicAudioVersion;
import com.subart.content.music.domain.MusicAudioVersionStatus;
import com.subart.content.music.domain.MusicDuplicateReviewStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 음원 버전 조회 결과. 창작자가 처리 상태와 측정값을 본다. 저장 위치와 내부 오류는 담지 않는다.
public record MusicAudioVersionView(
    UUID id,
    UUID trackId,
    int versionNo,
    MusicAudioVersionStatus status,
    MusicAudioRejectionReason rejectionReason,
    String format,
    Integer sampleRateHz,
    Short bitDepth,
    Short channels,
    Integer durationMs,
    BigDecimal integratedLufs,
    BigDecimal truePeakDbtp,
    BigDecimal playbackGainDb,
    int previewStartMs,
    int previewDurationMs,
    MusicDuplicateReviewStatus duplicateReviewStatus,
    Instant uploadExpiresAt,
    Instant createdAt,
    Instant readyAt
) {

    public static MusicAudioVersionView from(MusicAudioVersion version) {
        return new MusicAudioVersionView(
            version.getId(),
            version.getTrackId(),
            version.getVersionNo(),
            version.getStatus(),
            version.getRejectionReason(),
            version.getSpec() == null ? null : version.getSpec().getFormat(),
            version.getSpec() == null ? null : version.getSpec().getSampleRateHz(),
            version.getSpec() == null ? null : version.getSpec().getBitDepth(),
            version.getSpec() == null ? null : version.getSpec().getChannels(),
            version.getSpec() == null ? null : version.getSpec().getDurationMs(),
            version.getLoudness() == null ? null : version.getLoudness().getIntegratedLufs(),
            version.getLoudness() == null ? null : version.getLoudness().getTruePeakDbtp(),
            version.getLoudness() == null ? null : version.getLoudness().getPlaybackGainDb(),
            version.getPreview().getStartMs(),
            version.getPreview().getDurationMs(),
            version.getDuplicateReviewStatus(),
            version.getUploadExpiresAt(),
            version.getCreatedAt(),
            version.getReadyAt()
        );
    }
}
