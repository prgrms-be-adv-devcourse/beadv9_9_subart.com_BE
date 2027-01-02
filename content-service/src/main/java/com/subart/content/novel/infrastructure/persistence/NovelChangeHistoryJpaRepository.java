package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelChangeHistory;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface NovelChangeHistoryJpaRepository extends JpaRepository<NovelChangeHistory, Long> {
}
