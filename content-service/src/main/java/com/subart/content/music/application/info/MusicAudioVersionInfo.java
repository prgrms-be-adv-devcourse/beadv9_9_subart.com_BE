package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicAudioRejectionReason;
import com.subart.content.music.domain.MusicAudioVersion;
import com.subart.content.music.domain.MusicAudioVersionStatus;
import com.subart.content.music.domain.MusicDuplicateReviewStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 음원 버전을 만들거나 처리한 결과. 음향 지문은 크고 내부에서만 쓰므로 담지 않는다.
public record MusicAudioVersionInfo(
    UUID id,
    UUID trackId,
    int versionNo,
    MusicAudioVersionStatus status,
    String uploadObjectKey,
    Instant uploadExpiresAt,
    long declaredSizeBytes,
    String sourceObjectKey,
    String sourceChecksumSha256,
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
    String waveformObjectKey,
    UUID duplicateOfTrackId,
    MusicDuplicateReviewStatus duplicateReviewStatus,
    Instant duplicateReviewedAt,
    UUID selfDuplicateOfTrackId,
    MusicAudioRejectionReason rejectionReason,
    short attemptCount,
    String lastError,
    Instant createdAt,
    Instant readyAt
) {

    public static MusicAudioVersionInfo from(MusicAudioVersion version) {
        return new MusicAudioVersionInfo(
            version.getId(),
            version.getTrackId(),
            version.getVersionNo(),
            version.getStatus(),
            version.getUploadObjectKey(),
            version.getUploadExpiresAt(),
            version.getDeclaredSizeBytes(),
            version.getSource() == null ? null : version.getSource().getObjectKey(),
            version.getSource() == null ? null : version.getSource().getChecksumSha256(),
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
            version.getWaveformObjectKey(),
            version.getDuplicateOfTrackId(),
            version.getDuplicateReviewStatus(),
            version.getDuplicateReviewedAt(),
            version.getSelfDuplicateOfTrackId(),
            version.getRejectionReason(),
            version.getAttemptCount(),
            version.getLastError(),
            version.getCreatedAt(),
            version.getReadyAt()
        );
    }
}
