package com.subart.content.music.application.command;

import com.subart.content.music.domain.MusicReleaseType;

import java.util.UUID;

// 릴리스 작성(F-M02).
public record CreateReleaseCommand(
    UUID ownerCreatorId,  // 요청한 창작자. 릴리스의 소유자가 된다
    UUID artistId,
    String title,
    MusicReleaseType releaseType,
    String genreCode,
    String description,
    boolean explicit
) {
}
