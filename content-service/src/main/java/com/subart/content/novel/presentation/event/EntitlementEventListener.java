package com.subart.content.novel.presentation.event;

import com.subart.common.error.BusinessException;
import com.subart.common.event.EntitlementGranted;
import com.subart.common.event.EntitlementStatusChanged;
import com.subart.common.event.EventMessage;
import com.subart.common.event.EventTopics;
import com.subart.common.event.EventType;
import com.subart.content.novel.application.NovelReadingEligibilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.SameIntervalTopicReuseStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// order-service가 보낸 대여 이용권의 생성, 복원, 회수를 받아 열람 자격에 반영한다. 규칙은 유스케이스와 엔터티가 판단한다.
//
// 처리하지 못한 메시지는 이렇게 나눈다. 정산의 PaymentEventListener와 같다.
// - 잠시 뒤 다시 하면 되는 것(회수가 생성보다 먼저 옴, DB 오류 같은 일시적 실패): order.entitlement.retry 토픽으로 옮겨 다시 시도한다
// - 다시 해도 같은 것(읽을 수 없는 메시지, 업무 규칙에 어긋난 것)과 한도까지 실패한 것: order.entitlement.dlt 토픽에 남기고 운영자가 확인한다
@Slf4j
@Component
@RequiredArgsConstructor
public class EntitlementEventListener {

    private final NovelReadingEligibilityService novelReadingEligibilityService;
    private final JsonMapper jsonMapper;

    // 간격이 늘 같아서 다시 시도할 메시지를 두는 토픽은 하나면 된다(SINGLE_TOPIC)
    @RetryableTopic(
        attempts = "${content.novel.entitlement-event.attempts}",
        backOff = @BackOff(delayString = "${content.novel.entitlement-event.retry-delay-ms}"),
        sameIntervalTopicReuseStrategy = SameIntervalTopicReuseStrategy.SINGLE_TOPIC,
        retryTopicSuffix = EventTopics.RETRY_SUFFIX,
        dltTopicSuffix = EventTopics.DEAD_LETTER_SUFFIX,
        numPartitions = "" + EventTopics.PARTITIONS,
        exclude = RejectedEventException.class)
    @KafkaListener(topics = EventTopics.ENTITLEMENT)
    public void onMessage(String json) {
        EventMessage<JsonNode> message = read(json);
        try {
            handle(message);
        } catch (BusinessException e) {
            switch (e.getErrorCode().messageFailureKind()) {
                case DUPLICATE -> log.info("이미 처리한 이벤트라 넘어간다: {} {}", message.eventType(), message.eventId());
                case RETRY -> throw e;
                case REJECTED -> throw new RejectedEventException(message.eventType() + " " + message.eventId(), e);
            }
        }
    }

    // 끝내 처리하지 못했다. 메시지는 토픽에 남아 있다. 여기 온 생성 이벤트는 돈을 낸 회원이 아직 읽지 못한다는 뜻이라 바로 확인해야 한다
    @DltHandler
    public void onDeadLetter(ConsumerRecord<String, String> record,
                             @Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String reason) {
        log.error("열람 자격에 반영하지 못한 이벤트. 확인이 필요하다: topic={}, partition={}, offset={}, key={}, 원인={}",
            record.topic(), record.partition(), record.offset(), record.key(), reason);
    }

    private void handle(EventMessage<JsonNode> message) {
        // 모르는 종류는 넘어간다. 보내는 쪽이 종류를 먼저 늘릴 수 있다
        EventType type = EventType.find(message.eventType()).orElse(null);
        if (type == null) {
            log.info("모르는 이벤트 종류라 넘어간다: {} {}", message.eventType(), message.eventId());
            return;
        }
        switch (type) {
            case ENTITLEMENT_GRANTED -> novelReadingEligibilityService.grant(withPayload(message, EntitlementGranted.class));
            case ENTITLEMENT_RESTORED -> novelReadingEligibilityService.restore(withPayload(message, EntitlementStatusChanged.class));
            case ENTITLEMENT_REVOKED -> novelReadingEligibilityService.revoke(withPayload(message, EntitlementStatusChanged.class));
            default -> log.info("소설이 쓰지 않는 이벤트라 넘어간다: {} {}", type, message.eventId());
        }
    }

    // JSON이 아니거나 필수 값이 빠진 메시지는 다시 읽어도 같다
    private EventMessage<JsonNode> read(String json) {
        try {
            return jsonMapper.readValue(json, new TypeReference<>() { });
        } catch (JacksonException e) {
            throw new RejectedEventException("읽을 수 없는 메시지", e);
        }
    }

    // 본문을 그 종류의 클래스로 읽어 같은 이벤트에 담는다
    private <T> EventMessage<T> withPayload(EventMessage<JsonNode> message, Class<T> payloadType) {
        try {
            T payload = jsonMapper.treeToValue(message.payload(), payloadType);
            return new EventMessage<>(message.eventId(), message.eventType(), message.source(), message.aggregateType(),
                message.aggregateId(), message.sequence(), message.occurredAt(), message.correlationId(), payload);
        } catch (JacksonException e) {
            throw new RejectedEventException("본문을 읽을 수 없음: " + message.eventType() + " " + message.eventId(), e);
        }
    }
}
