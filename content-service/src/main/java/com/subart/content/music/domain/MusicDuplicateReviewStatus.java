package com.subart.content.music.domain;

public enum MusicDuplicateReviewStatus {
    PENDING,        // 관리자 검토 대기. 발매에 쓸 수 없다
    CLEARED,        // 오탐으로 판정. 발매에 쓸 수 있다
    CONFIRMED       // 도용으로 판정. 발매와 확인 재생을 모두 막는다
}
