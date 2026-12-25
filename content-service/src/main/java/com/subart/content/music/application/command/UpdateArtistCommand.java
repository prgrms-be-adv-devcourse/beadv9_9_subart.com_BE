package com.subart.content.music.application.command;

import java.util.List;
import java.util.UUID;

// 아티스트 수정(F-M01). null인 항목은 바꾸지 않는다.
public record UpdateArtistCommand(
    UUID artistId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    String name,
    String bio,
    List<String> genreCodes  // null이 아니면 장르 전체를 이 목록으로 바꾼다
) {
}
