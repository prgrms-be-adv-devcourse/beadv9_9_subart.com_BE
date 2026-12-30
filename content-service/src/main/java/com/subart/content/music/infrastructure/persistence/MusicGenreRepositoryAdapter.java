package com.subart.content.music.infrastructure.persistence;

import com.subart.content.music.domain.MusicGenre;
import com.subart.content.music.domain.MusicGenreRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

// domain의 MusicGenreRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다.
@Repository
class MusicGenreRepositoryAdapter implements MusicGenreRepository {

    private final MusicGenreJpaRepository jpaRepository;

    MusicGenreRepositoryAdapter(MusicGenreJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<MusicGenre> findActiveInDisplayOrder() {
        return jpaRepository.findActiveInDisplayOrder();
    }

    @Override
    public List<MusicGenre> findActiveByCodes(Collection<String> codes) {
        return jpaRepository.findActiveByCodeIn(codes);
    }

    @Override
    public List<MusicGenre> findActiveByIds(Collection<Long> ids) {
        return jpaRepository.findActiveByIdIn(ids);
    }
}
