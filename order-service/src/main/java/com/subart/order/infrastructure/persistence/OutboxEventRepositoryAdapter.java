package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// domain의 OutboxEventRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class OutboxEventRepositoryAdapter implements OutboxEventRepository {

    private final OutboxEventJpaRepository jpaRepository;

    @Override
    public void save(OutboxEvent event) {
        jpaRepository.save(event);
    }

    @Override
    public Optional<OutboxEvent> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<OutboxEvent> findUnpublishedAfter(long id, int limit) {
        return jpaRepository.findByPublishedAtIsNullAndIdGreaterThanOrderById(id, Limit.of(limit));
    }
}
