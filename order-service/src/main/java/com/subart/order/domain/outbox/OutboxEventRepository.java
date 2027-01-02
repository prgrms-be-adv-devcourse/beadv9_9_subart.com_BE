package com.subart.order.domain.outbox;

import java.util.List;
import java.util.Optional;

// 보낼 이벤트의 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface OutboxEventRepository {

    void save(OutboxEvent event);

    Optional<OutboxEvent> findById(Long id);

    // 아직 보내지 않은 이벤트를 저장한 순서대로 읽는다. 실패로 표시한 이벤트도 들어 있다
    List<OutboxEvent> findUnpublishedAfter(long id, int limit);
}
