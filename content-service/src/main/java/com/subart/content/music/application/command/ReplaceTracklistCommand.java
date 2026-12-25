package com.subart.content.music.application.command;

import java.util.List;
import java.util.UUID;

// 트랙리스트 전체 교체(F-M02).
public record ReplaceTracklistCommand(
    UUID releaseId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    long revision,  // 화면이 읽어 간 revision. 다르면 충돌이다
    List<TracklistEntryCommand> entries
) {
}
