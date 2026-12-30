package com.subart.content.music.infrastructure.persistence;

import com.subart.content.music.domain.MusicGenre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface MusicGenreJpaRepository extends JpaRepository<MusicGenre, Long> {

    // 표시 순서가 같으면 코드 순서로 둬서 결과가 늘 같게 한다.
    @Query("select g from MusicGenre g where g.isActive = true order by g.sortOrder, g.code")
    List<MusicGenre> findActiveInDisplayOrder();

    @Query("select g from MusicGenre g where g.isActive = true and g.code in :codes")
    List<MusicGenre> findActiveByCodeIn(@Param("codes") Collection<String> codes);

    @Query("select g from MusicGenre g where g.isActive = true and g.id in :ids")
    List<MusicGenre> findActiveByIdIn(@Param("ids") Collection<Long> ids);
}
