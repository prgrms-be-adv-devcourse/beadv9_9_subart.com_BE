package com.subart.content.common.infrastructure.persistence;

import com.subart.content.common.domain.InboxConsumer;
import com.subart.content.common.domain.InboxEvent;
import com.subart.content.common.domain.InboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

// domain의 InboxEventRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class InboxEventRepositoryImpl implements InboxEventRepository {

    private final InboxEventJpaRepository inboxEventJpaRepository;

    @Override
    public boolean exists(UUID eventId, InboxConsumer consumer) {
        return inboxEventJpaRepository.existsByEventIdAndConsumer(eventId, consumer);
    }

    @Override
    public void save(InboxEvent event) {
        inboxEventJpaRepository.save(event);
    }
}
