package com.subart.content.music.application.command;

import com.subart.content.music.domain.MusicReleaseType;

// 릴리스 작성(F-M02).
public record CreateReleaseCommand(
    Long ownerCreatorId,  // 요청한 창작자. 릴리스의 소유자가 된다
    Long artistId,
    String title,
    MusicReleaseType releaseType,
    Long genreId,
    String description,
    boolean explicit
) {
}
