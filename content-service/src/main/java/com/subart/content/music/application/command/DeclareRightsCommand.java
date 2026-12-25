package com.subart.content.music.application.command;

import java.util.UUID;

// 권리 확인 다시 내기(F-M04).
public record DeclareRightsCommand(
    UUID trackId,
    UUID audioVersionId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    RightsDeclarationCommand rights
) {
}
