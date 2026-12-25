package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicRightsDeclarationInfo;
import com.subart.content.music.domain.MusicTrustSociety;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

// 권리 확인 응답(F-M04).
@Schema(description = "권리 확인")
public record RightsDeclarationResponse(
    @Schema(description = "권리 확인 식별자") UUID id,
    @Schema(description = "음원 버전") UUID audioVersionId,
    @Schema(description = "작사·작곡 권리를 갖고 있는지") boolean ownsCompositionRights,
    @Schema(description = "신탁 단체") MusicTrustSociety trustSociety,
    @Schema(description = "녹음물 권리를 갖고 있는지") boolean ownsRecordingRights,
    @Schema(description = "다른 사람의 음원·샘플을 썼는지") boolean usesThirdPartySamples,
    @Schema(description = "샘플 이용허락을 받았는지") Boolean samplesCleared,
    @Schema(description = "다른 플랫폼·유통사에서 발매했는지") boolean releasedElsewhere,
    @Schema(description = "재등록 책임 고지를 확인한 시각") Instant priorReleaseAckAt,
    @Schema(description = "확인 시각") Instant declaredAt
) {

    public static RightsDeclarationResponse from(MusicRightsDeclarationInfo info) {
        return new RightsDeclarationResponse(
            info.id(),
            info.audioVersionId(),
            info.ownsCompositionRights(),
            info.trustSociety(),
            info.ownsRecordingRights(),
            info.usesThirdPartySamples(),
            info.samplesCleared(),
            info.releasedElsewhere(),
            info.priorReleaseAckAt(),
            info.declaredAt()
        );
    }
}
