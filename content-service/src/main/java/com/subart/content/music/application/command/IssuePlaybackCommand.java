package com.subart.content.music.application.command;

import java.util.UUID;

// 전곡 재생 허가 요청(F-M11).
public record IssuePlaybackCommand(
    UUID userId,  // 요청한 회원
    UUID trackId
) {
}
