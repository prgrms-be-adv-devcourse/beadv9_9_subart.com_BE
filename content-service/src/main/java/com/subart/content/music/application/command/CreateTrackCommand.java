package com.subart.content.music.application.command;

import com.subart.content.common.domain.AiDisclosure;


import java.util.List;
import java.util.UUID;

// 트랙 등록(F-M04).
public record CreateTrackCommand(
    UUID ownerCreatorId,  // 요청한 창작자. 트랙의 소유자가 된다
    UUID primaryArtistId,
    String title,
    String isrc,
    String language,
    String genreCode,
    String lyrics,
    boolean inst,  // 연주곡이면 true
    boolean explicit,
    AiDisclosure aiDisclosure,
    List<TrackCreditCommand> credits
) {
}
