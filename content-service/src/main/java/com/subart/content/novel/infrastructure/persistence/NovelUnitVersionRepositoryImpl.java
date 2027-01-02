package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelUnitVersion;
import com.subart.content.novel.domain.NovelUnitVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// domain의 NovelUnitVersionRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelUnitVersionRepositoryImpl implements NovelUnitVersionRepository {

    private final NovelUnitVersionJpaRepository novelUnitVersionJpaRepository;

    @Override
    public Optional<NovelUnitVersion> findById(Long id) {
        return novelUnitVersionJpaRepository.findById(id);
    }
}
