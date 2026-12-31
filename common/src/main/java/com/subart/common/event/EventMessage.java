package com.subart.common.event;

import java.time.Instant;
import java.util.UUID;

// 모든 이벤트가 쓰는 바깥 모양. 본문은 payload에 있다
public record EventMessage<T>(
        UUID eventId,           // 이벤트마다 하나. 다시 보내도 같다. 받는 쪽은 이 값으로 중복을 거른다
        String eventType,       // EventType의 이름. 모르는 종류가 와도 읽을 수 있게 글자로 둔다
        ServiceName source,
        String aggregateType,   // AggregateType의 이름. aggregateId가 무엇의 식별자인지 알려 준다
        Long aggregateId,       // 이벤트가 생긴 대상의 식별자. 보내는 서비스가 채운다
        long sequence,          // 그 대상에서 몇 번째 이벤트인지. 1부터 센다
        Instant occurredAt,     // 일이 일어난 시각. 보낸 시각이 아니다
        UUID correlationId,     // 요청의 번호. 없을 수 있다
        T payload
) {

    public EventMessage {
        if (eventId == null || eventType == null || source == null || aggregateType == null || aggregateId == null || occurredAt == null || payload == null)
            throw new IllegalArgumentException("이벤트의 번호, 종류, 보낸 서비스, 대상, 발생 시각, 본문은 비울 수 없음");
        if (sequence < 1)
            throw new IllegalArgumentException("순번은 1부터 시작함: " + sequence);
    }

    // 보내는 서비스는 이 메서드로 만든다. 대상의 종류는 이벤트의 종류가 정하므로 따로 받지 않는다
    public static <T extends Record> EventMessage<T> of(EventType type, UUID eventId, ServiceName source, Long aggregateId,
                                                        long sequence, Instant occurredAt, UUID correlationId, T payload) {
        if (!type.payloadType().isInstance(payload))
            throw new IllegalArgumentException(type + "의 본문이 아님: " + payload);
        return new EventMessage<>(eventId, type.name(), source, type.aggregateType().name(), aggregateId, sequence, occurredAt, correlationId, payload);
    }
}
