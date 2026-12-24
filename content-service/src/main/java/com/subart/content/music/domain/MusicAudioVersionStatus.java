package com.subart.content.music.domain;

public enum MusicAudioVersionStatus {
    UPLOAD_PENDING,     // 업로드 URL 발급, 파일 도착 전
    UPLOADED,           // 격리 저장소에 파일 도착
    VALIDATING,         // 형식·디코딩·길이·크기 검증 중
    TRANSCODING,        // HLS 재생본·라우드니스·파형·지문 생성 중
    READY,              // 재생 가능. 이후 바뀌지 않는다
    REJECTED,           // 파일 문제. 다시 올려야 한다
    FAILED              // 시스템 문제. 재시도 한도 초과
}
