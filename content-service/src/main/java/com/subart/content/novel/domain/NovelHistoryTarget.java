package com.subart.content.novel.domain;

// 변경 이력이 가리키는 대상의 종류
// 컬럼 하나가 바뀐 일(예: 회차의 썸네일)은 종류를 따로 두지 않는다.
// 그 대상의 UPDATED로 남기고, 바뀐 값은 beforeData와 afterData에 있다.
public enum NovelHistoryTarget {
    GENRE,          // 소설 장르
    TAG,            // 소설 태그. 작품에 붙이고 뗀 일은 시리즈의 이력으로 적는다
    SERIES,         // 시리즈
    SEASON,         // 시즌
    UNIT,           // 회차. 버전을 올린 일도 회차의 이력으로 적는다
    COMMENT,        // 댓글이나 답글
    REVIEW,         // 리뷰
    BANNER          // 배너 편성
}
