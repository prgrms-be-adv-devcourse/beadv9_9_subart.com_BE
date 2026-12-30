package com.subart.content.music.application.command;

import java.util.List;

// 아티스트 등록(F-M01).
public record CreateArtistCommand(
    Long ownerCreatorId,  // 요청한 창작자. 아티스트의 소유자가 된다
    String name,
    String bio,
    List<String> genreCodes
) {
}
