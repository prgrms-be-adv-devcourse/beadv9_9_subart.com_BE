package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicRightsDeclaration;
import com.subart.content.music.domain.MusicTrustSociety;

import java.time.Instant;
import java.util.UUID;

// 권리 확인을 낸 결과. 고치지 않고 다시 낸다.
public record MusicRightsDeclarationInfo(
    UUID id,
    UUID audioVersionId,
    UUID trackId,
    UUID declaredByCreatorId,
    boolean ownsCompositionRights,
    MusicTrustSociety trustSociety,
    boolean ownsRecordingRights,
    boolean usesThirdPartySamples,
    Boolean samplesCleared,
    boolean releasedElsewhere,
    Instant priorReleaseAckAt,
    UUID policyVersionId,
    Instant declaredAt
) {

    public static MusicRightsDeclarationInfo from(MusicRightsDeclaration declaration) {
        return new MusicRightsDeclarationInfo(
            declaration.getId(),
            declaration.getAudioVersion().getId(),
            declaration.getTrackId(),
            declaration.getDeclaredByCreatorId(),
            declaration.isOwnsCompositionRights(),
            declaration.getTrustSociety(),
            declaration.isOwnsRecordingRights(),
            declaration.isUsesThirdPartySamples(),
            declaration.getSamplesCleared(),
            declaration.isReleasedElsewhere(),
            declaration.getPriorReleaseAckAt(),
            declaration.getPolicyVersionId(),
            declaration.getDeclaredAt()
        );
    }
}
