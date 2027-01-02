package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelUnitVersion;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA 저장소. NovelUnitVersionRepositoryImpl만 쓴다.
interface NovelUnitVersionJpaRepository extends JpaRepository<NovelUnitVersion, Long> {
}
