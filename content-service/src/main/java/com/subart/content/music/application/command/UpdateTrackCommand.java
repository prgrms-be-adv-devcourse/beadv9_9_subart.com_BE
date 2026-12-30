package com.subart.content.music.application.command;

import com.subart.content.common.domain.AiDisclosure;


import java.util.List;
import java.util.UUID;

// 트랙 수정(F-M04). null인 항목은 바꾸지 않는다.
public record UpdateTrackCommand(
    UUID trackId,
    Long requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    String title,
    String isrc,
    String language,
    String genreCode,
    String lyrics,
    Boolean inst,
    Boolean explicit,
    AiDisclosure aiDisclosure,
    List<TrackCreditCommand> credits  // null이 아니면 크레딧 전체를 이 목록으로 바꾼다
) {
}
