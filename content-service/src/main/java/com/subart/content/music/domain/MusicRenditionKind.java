package com.subart.content.music.domain;

public enum MusicRenditionKind {
    FULL,       // 전곡. AES-128 세그먼트 암호화, 서명 쿠키 경로
    PREVIEW     // 미리듣기 구간. 암호화 없음, 공개 경로
}
