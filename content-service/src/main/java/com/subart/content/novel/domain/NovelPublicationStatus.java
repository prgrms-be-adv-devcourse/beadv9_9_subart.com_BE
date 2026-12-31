package com.subart.content.novel.domain;

public enum NovelPublicationStatus {
    DRAFT,          // 작성 중. 작가만 본다
    SCHEDULED,      // 공개를 예약함. scheduledAt에 PUBLISHED로 바뀐다
    PUBLISHED,      // 공개됨. 무료로 읽거나 대여할 수 있다
    HIDDEN,         // 작가가 내림. 목록과 새 대여에서 빠진다
    TAKEN_DOWN      // 관리자가 중단함. 아무도 새로 읽지 못한다
}
