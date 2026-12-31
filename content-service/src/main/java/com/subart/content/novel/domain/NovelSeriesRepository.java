package com.subart.content.novel.domain;

import java.util.Optional;

// 시리즈 저장소. 구현은 infrastructure의 어댑터가 한다.
// 시즌의 저장소는 따로 두지 않는다. 시리즈와 함께 읽고 저장한다.
public interface NovelSeriesRepository {

    Optional<NovelSeries> findById(Long id);

    // 새 시리즈를 저장하거나 바뀐 내용을 반영한다. 바로 DB에 반영한다.
    // 고칠 시리즈는 같은 트랜잭션에서 findById로 읽은 것이어야 한다.
    // 읽은 뒤에 다른 요청이 같은 시리즈나 그 시즌을 바꿨으면 SERIES_EDIT_CONFLICT를 던진다.
    void save(NovelSeries series);
}
