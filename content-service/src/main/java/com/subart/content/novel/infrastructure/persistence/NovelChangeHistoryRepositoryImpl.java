package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelChangeHistory;
import com.subart.content.novel.domain.NovelChangeHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

// domain의 NovelChangeHistoryRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelChangeHistoryRepositoryImpl implements NovelChangeHistoryRepository {

    private final NovelChangeHistoryJpaRepository novelChangeHistoryJpaRepository;

    @Override
    public void save(NovelChangeHistory history) {
        novelChangeHistoryJpaRepository.save(history);
    }
}
