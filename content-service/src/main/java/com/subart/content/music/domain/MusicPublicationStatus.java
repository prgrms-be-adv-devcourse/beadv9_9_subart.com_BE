package com.subart.content.music.domain;

public enum MusicPublicationStatus {
    DRAFT,          // 작성 중. 청취자에게 보이지 않음
    SCHEDULED,      // 발매 예약
    PUBLISHED,      // 발매됨. 판매·미리듣기·소장자 재생 가능
    HIDDEN,         // 판매 중지(창작자). 소장자 재생은 허용
    TAKEN_DOWN      // 게시 중단(관리자). 새 재생 허가 중지
}
