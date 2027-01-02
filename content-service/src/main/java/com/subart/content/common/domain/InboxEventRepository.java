package com.subart.content.common.domain;

import java.util.UUID;

// 받은 이벤트 저장소. 구현은 infrastructure의 InboxEventRepositoryImpl이 한다.
public interface InboxEventRepository {

    boolean exists(UUID eventId, InboxConsumer consumer);

    void save(InboxEvent event);
}
