package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitWithSeason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface NovelUnitJpaRepository extends JpaRepository<NovelUnit, Long> {

    // 회차가 50개여도 SQL은 한 번이다. 시리즈는 주인의 id만 읽는다(소개 같은 긴 글은 읽지 않는다).
    @Query("""
        select new com.subart.content.novel.domain.NovelUnitWithSeason(u, s, r.ownerCreatorId)
        from NovelUnit u
        join NovelSeason s on s.id = u.seasonId
        join s.series r
        where u.id in :unitIds
        order by u.id
        """)
    List<NovelUnitWithSeason> findAllWithSeason(@Param("unitIds") Collection<Long> unitIds);
}
