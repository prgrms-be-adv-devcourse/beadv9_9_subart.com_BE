package com.subart.content.music.application.command;

import java.util.UUID;

// 음원 버전 만들기(F-M03·04·05). 업로드 URL을 받기 전에 신고 크기, 미리듣기 구간, 권리 확인을 낸다.
public record CreateAudioVersionCommand(
    UUID trackId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    long declaredSizeBytes,
    int previewStartMs,
    int previewDurationMs,
    RightsDeclarationCommand rights
) {
}
