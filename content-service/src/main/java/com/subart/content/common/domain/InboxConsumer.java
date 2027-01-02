package com.subart.content.common.domain;

// 이벤트를 받아 처리하는 우리 코드. 음악과 소설이 같은 이벤트를 각자 처리할 수 있어 따로 적는다
public enum InboxConsumer {
    NOVEL_READING_ELIGIBILITY,      // 소설 열람 자격에 반영
    MUSIC_PLAYBACK_ELIGIBILITY      // 음악 재생 자격에 반영. 아직 쓰는 곳이 없다
}
