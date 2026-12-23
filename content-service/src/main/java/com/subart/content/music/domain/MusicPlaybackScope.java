package com.subart.content.music.domain;

public enum MusicPlaybackScope {
    FULL,               // 소장자 전곡 재생. 재생 자격 ACTIVE에서만
    OWNER_CHECK,        // 창작자 본인 확인 재생. 스튜디오에서만 발급한다(BR-M19)
    ADMIN_REVIEW        // 관리자 검토 재생. 관리자 화면에서 검토 맥락이 있을 때만 발급한다(BR-M21)
}
