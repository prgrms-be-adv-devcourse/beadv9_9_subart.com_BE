package com.subart.content.novel.domain;

// 열람 자격의 상태. 대여 기간이 끝난 것은 상태로 두지 않고 endsAt으로 판단한다
public enum NovelEligibilityStatus {
    ACTIVE,         // 읽을 수 있다
    SUSPENDED,      // 환불을 처리하는 동안 열람을 멈췄다
    REVOKED         // 회수했다. 다시 읽을 수 없다
}
