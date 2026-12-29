package com.subart.content.novel.domain;

// 변경 이력에 적는, 일을 한 쪽의 종류
public enum NovelHistoryActor {
    CREATOR,        // 작품의 작가
    MEMBER,         // 글을 쓴 회원
    ADMIN,          // 관리자. 이유가 필수
    SYSTEM          // 예약 공개 같은 자동 작업
}
