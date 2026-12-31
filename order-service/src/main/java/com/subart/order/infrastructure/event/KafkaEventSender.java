package com.subart.order.infrastructure.event;

import com.subart.common.event.EventMessage;
import com.subart.common.event.ServiceName;
import com.subart.order.application.event.EventSender;
import com.subart.order.application.event.UnsendableEventException;
import com.subart.order.domain.outbox.OutboxEvent;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

// 저장한 이벤트를 EventMessage의 JSON으로 바꿔 Kafka로 보낸다. 키는 숫자를 글자로 바꾼 값이다
@Component
@RequiredArgsConstructor
class KafkaEventSender implements EventSender {

    private final KafkaTemplate<String, String> kafka;
    private final KafkaAdmin admin;
    private final JsonMapper jsonMapper;

    private boolean topicsReady;        // 릴레이는 한 번에 한 스레드만 부른다

    @Override
    public void send(OutboxEvent event) {
        String message = toMessage(event);
        createTopics();
        try {
            // 기다리는 시간은 Kafka 설정(max.block.ms, delivery.timeout.ms)이 정한다.
            // 여기서 먼저 포기하면 아직 보내는 중인 이벤트를 또 보내게 된다
            kafka.send(event.getEventType().topic(), event.getMessageKey().toString(), message).join();
        } catch (RuntimeException e) {
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
            if (cause instanceof RecordTooLargeException)
                throw new UnsendableEventException(cause);
            throw new IllegalStateException(cause.toString(), e);
        }
    }

    private String toMessage(OutboxEvent event) {
        try {
            Record payload = jsonMapper.readValue(event.getPayload(), event.getEventType().payloadType());
            // 요청 번호(correlationId)는 주문에 아직 만드는 곳이 없다
            return jsonMapper.writeValueAsString(EventMessage.of(event.getEventType(), event.getEventId(), ServiceName.ORDER_SERVICE,
                    event.getAggregateId(), event.getAggregateSeq(), event.getOccurredAt(), null, payload));
        } catch (JacksonException | IllegalArgumentException e) {
            throw new UnsendableEventException(e);
        }
    }

    // 서비스를 시작할 때 만들면 Kafka가 꺼져 있을 때 시작이 늦어지고 토픽도 생기지 않는다. 그래서 처음 보낼 때 만든다.
    // 브로커가 토픽을 알아서 만들게 두면 파티션 수가 EventTopics.PARTITIONS와 달라진다
    private void createTopics() {
        if (topicsReady)
            return;
        if (!admin.initialize())
            throw new IllegalStateException("Kafka에 연결하지 못해 토픽을 확인할 수 없음");
        topicsReady = true;
    }
}
