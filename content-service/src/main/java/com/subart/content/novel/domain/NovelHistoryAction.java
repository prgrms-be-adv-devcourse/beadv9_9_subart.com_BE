package com.subart.content.novel.domain;

// 변경 이력에 적는 일의 종류
public enum NovelHistoryAction {
    CREATED,                    // 새로 만듦
    UPDATED,                    // 값을 고침
    DELETED,                    // 지움
    VERSION_ADDED,              // 회차에 새 원고 버전을 올림
    SCHEDULED,                  // 공개나 노출을 예약함
    SCHEDULE_CANCELED,          // 예약을 취소함
    PUBLISHED,                  // 공개하거나 노출을 시작함
    PUBLISHED_VERSION_CHANGED,  // 독자가 읽는 버전을 바꿈
    HIDDEN,                     // 내리거나 가림
    RESTORED,                   // 다시 보이게 함
    TAKEN_DOWN,                 // 관리자가 게시를 중단함
    ENDED                       // 배너 노출을 끝냄
}
