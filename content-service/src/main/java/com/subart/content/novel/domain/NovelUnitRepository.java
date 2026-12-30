package com.subart.content.novel.domain;

import java.util.Collection;
import java.util.List;

// 회차 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface NovelUnitRepository {

    // 회차를 시즌, 작품의 주인과 함께 한 번에 읽는다. 회차 id 순서다. 없는 회차는 결과에서 빠진다.
    List<NovelUnitWithSeason> findAllWithSeason(Collection<Long> unitIds);
}
