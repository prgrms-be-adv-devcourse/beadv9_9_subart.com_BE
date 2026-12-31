package com.subart.order.domain.outbox;

// 보낼 이벤트의 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface OutboxEventRepository {

    void save(OutboxEvent event);
}
