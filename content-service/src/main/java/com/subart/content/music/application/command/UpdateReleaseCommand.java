package com.subart.content.music.application.command;

import com.subart.content.music.domain.MusicReleaseType;

import java.util.UUID;

// 릴리스 수정(F-M02). null인 항목은 바꾸지 않는다.
public record UpdateReleaseCommand(
    UUID releaseId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    String title,
    MusicReleaseType releaseType,
    String genreCode,
    String description,
    Boolean explicit
) {
}
