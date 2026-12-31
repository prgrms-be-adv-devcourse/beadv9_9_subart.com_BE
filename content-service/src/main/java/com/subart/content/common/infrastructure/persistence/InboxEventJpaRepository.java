package com.subart.content.common.infrastructure.persistence;

import com.subart.content.common.domain.InboxConsumer;
import com.subart.content.common.domain.InboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// Spring Data JPA 저장소. InboxEventRepositoryImpl만 쓴다.
interface InboxEventJpaRepository extends JpaRepository<InboxEvent, Long> {

    boolean existsByEventIdAndConsumer(UUID eventId, InboxConsumer consumer);
}
