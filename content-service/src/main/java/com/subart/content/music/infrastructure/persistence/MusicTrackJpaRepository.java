package com.subart.content.music.infrastructure.persistence;

import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.MusicTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface MusicTrackJpaRepository extends JpaRepository<MusicTrack, UUID> {

    boolean existsByIsrc(Isrc isrc);
}
