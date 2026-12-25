package com.subart.content.music.application.command;

// 장르 등록(F-M19). 코드는 등록한 뒤에 바꾸지 못한다.
public record RegisterGenreCommand(
    String code,
    String displayName,
    short sortOrder
) {
}
