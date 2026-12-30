package com.subart.content.music.infrastructure.persistence;

import com.subart.content.music.domain.MusicArtist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Set;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface MusicArtistJpaRepository extends JpaRepository<MusicArtist, Long> {

    boolean existsByOwnerCreatorIdAndName(Long ownerCreatorId, String name);

    long countByIdIn(Set<Long> ids);
}
