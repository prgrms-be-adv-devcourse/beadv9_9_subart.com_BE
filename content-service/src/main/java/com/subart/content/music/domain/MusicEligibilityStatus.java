package com.subart.content.music.domain;

public enum MusicEligibilityStatus {
    ACTIVE,         // 전곡 재생 허가 발급 가능
    SUSPENDED,      // 환불 심사 중. 새 전곡 허가 중지(환불 규칙 보류 중이라 아직 쓰지 않는다)
    REVOKED         // 환불 완료 등으로 회수
}
