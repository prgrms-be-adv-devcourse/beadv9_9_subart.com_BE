package com.subart.content.music.application.command;

// 전곡 재생 허가 요청(F-M11).
public record IssuePlaybackCommand(
    Long userId,  // 요청한 회원
    Long trackId
) {
}
