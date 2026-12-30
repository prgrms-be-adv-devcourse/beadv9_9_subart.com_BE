package com.subart.content.music.application.command;

// 장르 수정(F-M19). null인 항목은 바꾸지 않는다.
public record UpdateGenreCommand(
    Long genreId,  // 고칠 장르
    String displayName,
    Short sortOrder,
    Boolean active
) {
}
