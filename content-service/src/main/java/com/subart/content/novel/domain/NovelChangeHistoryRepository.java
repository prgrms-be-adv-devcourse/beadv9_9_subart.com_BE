package com.subart.content.novel.domain;

// 변경 이력 저장소. 더하기만 한다. 구현은 infrastructure의 어댑터가 한다.
public interface NovelChangeHistoryRepository {

    void save(NovelChangeHistory history);
}
