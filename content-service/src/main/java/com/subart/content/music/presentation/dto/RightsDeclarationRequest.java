package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.DeclareRightsCommand;
import com.subart.content.music.application.command.RightsDeclarationCommand;
import com.subart.content.music.domain.MusicTrustSociety;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// 권리 확인 내용(F-M04). 음원 버전을 만들 때와 다시 낼 때 같이 쓴다.
@Schema(description = "권리 확인")
public record RightsDeclarationRequest(
    @Schema(description = "작사·작곡 권리를 갖고 있는지") @NotNull Boolean ownsCompositionRights,
    @Schema(description = "신탁 단체") @NotNull MusicTrustSociety trustSociety,
    @Schema(description = "녹음물 권리를 갖고 있는지") @NotNull Boolean ownsRecordingRights,
    @Schema(description = "다른 사람의 음원·샘플을 썼는지") @NotNull Boolean usesThirdPartySamples,
    @Schema(description = "샘플 이용허락을 받았는지. 샘플을 쓰지 않으면 보내지 않는다") Boolean samplesCleared,
    @Schema(description = "다른 플랫폼·유통사에서 발매했는지") @NotNull Boolean releasedElsewhere,
    @Schema(description = "재등록 책임 고지를 확인했는지") Boolean priorReleaseAcknowledged
) {

    public RightsDeclarationCommand toCommand() {
        return new RightsDeclarationCommand(ownsCompositionRights, trustSociety, ownsRecordingRights, usesThirdPartySamples,
            samplesCleared, releasedElsewhere, Boolean.TRUE.equals(priorReleaseAcknowledged));
    }

    public DeclareRightsCommand toCommand(UUID trackId, UUID audioVersionId, UUID creatorId) {
        return new DeclareRightsCommand(trackId, audioVersionId, creatorId, toCommand());
    }
}
