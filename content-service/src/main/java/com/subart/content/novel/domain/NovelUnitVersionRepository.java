package com.subart.content.novel.domain;

import java.util.Optional;

// 회차 버전 저장소. 구현은 infrastructure의 NovelUnitVersionRepositoryImpl이 한다.
public interface NovelUnitVersionRepository {

    Optional<NovelUnitVersion> findById(Long id);
}
