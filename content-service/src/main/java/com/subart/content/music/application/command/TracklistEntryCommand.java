package com.subart.content.music.application.command;

// 트랙리스트 한 줄.
public record TracklistEntryCommand(
    short discNo,
    short trackNo,
    Long trackId
) {
}
