package com.subart.content.music.application.command;

import java.time.Instant;
import java.util.UUID;

// 발매(F-M07).
public record PublishReleaseCommand(
    UUID releaseId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    Instant releaseAt  // 예약 발매 시각. null이면 바로 발매한다
) {
}
