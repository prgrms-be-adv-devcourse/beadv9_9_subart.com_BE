package com.subart.content.music.domain;

import java.util.UUID;

// 크레딧 한 줄의 내용. 목록에 넣은 순서가 표기 순서다. 규칙은 MusicTrack이 검사한다.
public record MusicTrackCreditLine(
    MusicCreditRole role,
    String displayName,
    UUID artistId               // 선택. 플랫폼 아티스트일 때만
) {
}
