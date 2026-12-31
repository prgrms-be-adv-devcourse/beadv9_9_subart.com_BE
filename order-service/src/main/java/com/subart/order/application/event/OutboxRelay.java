package com.subart.order.application.event;

import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// outbox_event에 저장한 이벤트를 저장한 순서대로 보낸다. 한 번에 서버 한 대만 보낸다(RelayLock).
// 보낸 뒤 기록하기 전에 서버가 꺼지면 같은 이벤트를 다시 보낸다. 받는 쪽은 eventId로 중복을 거른다
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private static final int BATCH_SIZE = 100;      // 한 번에 읽는 수. 한 차례에 보내는 수의 한도가 아니다

    private final RelayLock lock;
    private final OutboxEventRepository outboxEvents;
    private final EventSender sender;
    private final OutboxDeliveryRecorder deliveries;

    public void relay() {
        lock.runIfAcquired(this::sendAll);
    }

    private void sendAll() {
        Set<Destination> blocked = new HashSet<>();     // 앞의 이벤트가 실패로 표시돼 뒤의 이벤트가 기다리는 곳
        long lastId = 0;
        List<OutboxEvent> events;
        do {
            events = outboxEvents.findUnpublishedAfter(lastId, BATCH_SIZE);
            for (OutboxEvent event : events) {
                lastId = event.getId();
                Destination destination = Destination.of(event);
                if (event.isFailed())
                    blocked.add(destination);
                if (blocked.contains(destination))
                    continue;

                try {
                    sender.send(event);
                } catch (UnsendableEventException e) {
                    log.error("보낼 수 없는 이벤트라 실패로 표시함. 키가 같은 뒤의 이벤트는 기다림: id={}, eventType={}", event.getId(), event.getEventType(), e);
                    deliveries.recordUnsendable(event.getId(), e.getMessage());
                    blocked.add(destination);
                    continue;
                } catch (RuntimeException e) {
                    // 뒤의 이벤트도 실패할 원인이거나 원인을 모른다. 건너뛰면 순서가 바뀔 수 있어 이번 차례를 끝낸다
                    log.warn("이벤트를 보내지 못해 다음 차례에 다시 보냄: id={}, eventType={}, 원인={}", event.getId(), event.getEventType(), e.toString());
                    deliveries.recordFailure(event.getId(), e.toString());
                    return;
                }
                deliveries.recordPublished(event.getId());
            }
        } while (events.size() == BATCH_SIZE);
    }

    // Kafka는 토픽과 키가 모두 같은 메시지끼리만 순서를 지킨다. 결제와 이용권은 키의 숫자가 같아도 토픽이 다르다
    private record Destination(String topic, Long key) {

        static Destination of(OutboxEvent event) {
            return new Destination(event.getEventType().topic(), event.getMessageKey());
        }
    }
}
