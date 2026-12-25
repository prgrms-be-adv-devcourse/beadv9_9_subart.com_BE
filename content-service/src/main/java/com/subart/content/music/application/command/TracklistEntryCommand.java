package com.subart.content.music.application.command;

import java.util.UUID;

// 트랙리스트 한 줄.
public record TracklistEntryCommand(
    short discNo,
    short trackNo,
    UUID trackId
) {
}
