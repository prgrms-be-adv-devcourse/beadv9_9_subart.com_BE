package com.subart.content.music.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

// domain의 MusicArtistRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다.
@Repository
class MusicArtistRepositoryAdapter implements MusicArtistRepository {

    private static final String OWNER_NAME_UNIQUE = "uq_music_artist_owner_name";   // (owner_creator_id, name) 유일 인덱스

    private final MusicArtistJpaRepository jpaRepository;

    MusicArtistRepositoryAdapter(MusicArtistJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MusicArtist> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public boolean existsByOwnerAndName(Long ownerCreatorId, String name) {
        return jpaRepository.existsByOwnerCreatorIdAndName(ownerCreatorId, name);
    }

    @Override
    public boolean existAll(Set<UUID> ids) {
        return jpaRepository.countByIdIn(ids) == ids.size();
    }

    // SQL을 바로 내보낸다(saveAndFlush). 커밋 때까지 미루면 유일 조건 위반이 서비스 밖에서 터져 오류 코드로 바꿀 수 없다.
    @Override
    public MusicArtist save(MusicArtist artist) {
        try {
            return jpaRepository.saveAndFlush(artist);
        } catch (DataIntegrityViolationException e) {
            if (violates(e, OWNER_NAME_UNIQUE)) {
                throw new BusinessException(MusicErrorCode.ARTIST_NAME_DUPLICATED);
            }
            throw e;
        }
    }

    // 위반한 제약의 이름을 본다. 다른 제약 위반까지 활동명 중복으로 바꾸지 않으려는 것이다.
    private static boolean violates(DataIntegrityViolationException e, String constraintName) {
        return e.getCause() instanceof ConstraintViolationException violation
            && constraintName.equalsIgnoreCase(violation.getConstraintName());
    }
}
