package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicAudioVersionInfo;
import com.subart.content.music.application.view.MusicAudioVersionView;
import com.subart.content.music.domain.MusicAudioRejectionReason;
import com.subart.content.music.domain.MusicAudioVersionStatus;
import com.subart.content.music.domain.MusicDuplicateReviewStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 음원 버전 응답(F-M03). 처리 상태, 반려 사유, 측정값을 알려 준다.
@Schema(description = "음원 버전")
public record AudioVersionResponse(
    @Schema(description = "음원 버전 식별자") UUID id,
    @Schema(description = "트랙") UUID trackId,
    @Schema(description = "트랙 안의 버전 번호") int versionNo,
    @Schema(description = "처리 상태") MusicAudioVersionStatus status,
    @Schema(description = "반려 사유") MusicAudioRejectionReason rejectionReason,
    @Schema(description = "판별한 형식") String format,
    @Schema(description = "샘플레이트(Hz)") Integer sampleRateHz,
    @Schema(description = "PCM 비트 깊이") Short bitDepth,
    @Schema(description = "채널 수") Short channels,
    @Schema(description = "길이(ms)") Integer durationMs,
    @Schema(description = "통합 음량(LUFS)") BigDecimal integratedLufs,
    @Schema(description = "트루 피크(dBTP)") BigDecimal truePeakDbtp,
    @Schema(description = "재생 보정값(dB)") BigDecimal playbackGainDb,
    @Schema(description = "미리듣기 시작 위치(ms)") int previewStartMs,
    @Schema(description = "미리듣기 길이(ms)") int previewDurationMs,
    @Schema(description = "중복 의심 검토 상태") MusicDuplicateReviewStatus duplicateReviewStatus,
    @Schema(description = "업로드 URL 만료") Instant uploadExpiresAt,
    @Schema(description = "업로드 URL을 발급한 시각") Instant createdAt,
    @Schema(description = "재생할 수 있게 된 시각") Instant readyAt
) {

    public static AudioVersionResponse from(MusicAudioVersionInfo info) {
        return new AudioVersionResponse(
            info.id(),
            info.trackId(),
            info.versionNo(),
            info.status(),
            info.rejectionReason(),
            info.format(),
            info.sampleRateHz(),
            info.bitDepth(),
            info.channels(),
            info.durationMs(),
            info.integratedLufs(),
            info.truePeakDbtp(),
            info.playbackGainDb(),
            info.previewStartMs(),
            info.previewDurationMs(),
            info.duplicateReviewStatus(),
            info.uploadExpiresAt(),
            info.createdAt(),
            info.readyAt()
        );
    }

    public static AudioVersionResponse from(MusicAudioVersionView view) {
        return new AudioVersionResponse(
            view.id(),
            view.trackId(),
            view.versionNo(),
            view.status(),
            view.rejectionReason(),
            view.format(),
            view.sampleRateHz(),
            view.bitDepth(),
            view.channels(),
            view.durationMs(),
            view.integratedLufs(),
            view.truePeakDbtp(),
            view.playbackGainDb(),
            view.previewStartMs(),
            view.previewDurationMs(),
            view.duplicateReviewStatus(),
            view.uploadExpiresAt(),
            view.createdAt(),
            view.readyAt()
        );
    }
}
