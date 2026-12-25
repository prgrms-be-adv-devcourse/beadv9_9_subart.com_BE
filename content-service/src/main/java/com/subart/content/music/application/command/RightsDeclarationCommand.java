package com.subart.content.music.application.command;

import com.subart.content.music.domain.MusicTrustSociety;

// 권리 확인 내용(F-M04). 음원 버전을 만들 때와 다시 낼 때 같이 쓴다.
public record RightsDeclarationCommand(
    boolean ownsCompositionRights,
    MusicTrustSociety trustSociety,
    boolean ownsRecordingRights,
    boolean usesThirdPartySamples,
    Boolean samplesCleared,  // 샘플을 쓰지 않으면 null
    boolean releasedElsewhere,
    boolean priorReleaseAcknowledged  // 재등록 책임 고지를 확인했는지(BR-M18)
) {
}
