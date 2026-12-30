package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelUnitRepository;
import com.subart.content.novel.domain.NovelUnitWithSeason;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

// domain의 NovelUnitRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelUnitRepositoryAdapter implements NovelUnitRepository {

    private final NovelUnitJpaRepository novelUnitJpaRepository;

    @Override
    public List<NovelUnitWithSeason> findAllWithSeason(Collection<Long> unitIds) {
        return novelUnitJpaRepository.findAllWithSeason(unitIds);
    }
}
