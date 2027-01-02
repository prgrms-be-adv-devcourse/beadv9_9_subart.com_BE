package com.subart.content.novel.domain;

import java.util.List;
import java.util.Optional;

// 회차 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface NovelUnitRepository {

    Optional<NovelUnit> findById(Long id);

    // 회차를 시즌, 작품의 주인과 함께 한 번에 읽는다. 회차 id 순서다. 없는 회차는 결과에서 빠진다.
    List<NovelUnitWithSeason> findAllWithSeason(List<Long> unitIds);

    // 새 회차를 저장하거나 바뀐 내용을 반영한다. 바로 DB에 반영한다.
    // 고칠 회차는 같은 트랜잭션에서 findById로 읽은 것이어야 한다.
    // 읽은 뒤에 다른 요청이 같은 회차를 바꿨으면 UNIT_EDIT_CONFLICT, 같은 시즌에 같은 번호가 먼저 들어왔으면 UNIT_NUMBER_CONFLICT를 던진다.
    void save(NovelUnit unit);
}
