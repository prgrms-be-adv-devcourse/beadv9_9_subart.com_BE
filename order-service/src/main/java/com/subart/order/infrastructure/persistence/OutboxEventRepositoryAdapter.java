package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

// domain의 OutboxEventRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class OutboxEventRepositoryAdapter implements OutboxEventRepository {

    private final OutboxEventJpaRepository jpaRepository;

    @Override
    public void save(OutboxEvent event) {
        jpaRepository.save(event);
    }
}
