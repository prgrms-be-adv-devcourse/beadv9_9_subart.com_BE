package com.subart.order.application.event;

import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

// 이벤트를 보낸 결과를 저장한다. 하나 보낼 때마다 바로 커밋한다(REQUIRES_NEW).
// 잠금의 트랜잭션에 함께 묶으면, 도중에 서버가 꺼질 때 이미 보낸 이벤트의 기록까지 사라져 모두 다시 보낸다
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class OutboxDeliveryRecorder {

    private final OutboxEventRepository outboxEvents;

    public void recordPublished(Long eventId) {
        find(eventId).markPublished(Instant.now());
    }

    // 다음 차례에 다시 보낸다
    public void recordFailure(Long eventId, String error) {
        find(eventId).recordFailure(error);
    }

    // 사람이 고칠 때까지 보내지 않는다
    public void recordUnsendable(Long eventId, String error) {
        find(eventId).markFailed(error, Instant.now());
    }

    private OutboxEvent find(Long eventId) {
        return outboxEvents.findById(eventId)
                .orElseThrow(() -> new IllegalStateException("보낸 이벤트가 outbox_event에 없음: " + eventId));
    }
}
