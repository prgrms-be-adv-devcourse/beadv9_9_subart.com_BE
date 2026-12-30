package com.subart.content.music.domain;

import com.subart.content.common.domain.AiDisclosure;

// 트랙 정보 묶음. 트랙을 만들 때와 고칠 때 함께 쓴다. 규칙은 MusicTrack이 검사한다.
// 고칠 때도 모든 항목을 채워 넘긴다. 바꾸지 않을 항목에는 지금 값을 넣고, 지울 항목에는 null을 넣는다.
public record MusicTrackDetails(
    String title,
    Isrc isrc,                  // 선택
    String language,            // 선택
    Long genreId,               // 대표 장르 하나. MusicGenre.id
    String lyrics,              // 선택
    boolean inst,               // 연주곡이면 true. 이때 lyrics와 language는 null이어야 한다
    boolean explicit,
    AiDisclosure aiDisclosure
) {
}
