package com.subart.content.music.application.command;

import com.subart.content.music.domain.MusicCreditRole;

// 트랙 크레딧 한 줄. 목록의 순서가 표기 순서다.
public record TrackCreditCommand(
    MusicCreditRole role,
    String displayName,
    Long artistId  // 플랫폼 아티스트일 때만
) {
}
