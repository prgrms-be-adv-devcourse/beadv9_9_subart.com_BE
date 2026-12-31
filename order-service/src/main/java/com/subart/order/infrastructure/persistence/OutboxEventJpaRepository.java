package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.outbox.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface OutboxEventJpaRepository extends JpaRepository<OutboxEvent, Long> {
}
