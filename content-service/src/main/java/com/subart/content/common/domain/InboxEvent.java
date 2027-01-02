package com.subart.content.common.domain;

import com.subart.common.event.EventMessage;
import com.subart.common.event.ServiceName;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// 다른 서비스에서 받아 처리한 이벤트 하나. 같은 이벤트를 두 번 받아도 한 번만 반영하려고 남긴다.
@Entity
@Getter
@Immutable // 처리한 기록이라 고치지 않는다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"event_id", "consumer"}))
public class InboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false)
    private UUID eventId;                   // 받은 이벤트의 번호. 보낸 서비스가 다시 보내도 같다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InboxConsumer consumer;         // 처리한 쪽

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceName sourceService;      // 보낸 서비스

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InboxEventType eventType;       // 이벤트의 종류

    @Column(nullable = false)
    private Long aggregateId;               // 이벤트가 생긴 대상. 이용권 이벤트면 이용권의 id

    @Column(nullable = false)
    private long aggregateSeq;              // 그 대상에서 몇 번째 이벤트인지

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String payload;                 // 받은 본문(JSON). 원인을 찾을 때 본다

    @Column
    private UUID correlationId;             // 보낸 쪽의 요청 번호. 없을 수 있다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InboxStatus status;             // 처리 결과

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant receivedAt;             // 받아서 처리한 시각

    // payload는 message의 본문을 JSON으로 바꾼 것이다. 저장은 application의 InboxEventRecorder로 한다.
    public static InboxEvent record(EventMessage<?> message, String payload, InboxConsumer consumer, InboxStatus status) {
        if (message == null)
            throw new IllegalArgumentException("받은 이벤트가 없음");
        if (payload == null)
            throw new IllegalArgumentException("받은 이벤트의 본문이 없음: " + message.eventId());
        if (consumer == null)
            throw new IllegalArgumentException("이벤트를 처리한 쪽이 없음: " + message.eventId());
        if (status == null)
            throw new IllegalArgumentException("이벤트의 처리 결과가 없음: " + message.eventId());

        InboxEvent event = new InboxEvent();
        event.eventId = message.eventId();
        event.consumer = consumer;
        event.sourceService = message.source();
        event.eventType = InboxEventType.valueOf(message.eventType());
        event.aggregateId = message.aggregateId();
        event.aggregateSeq = message.sequence();
        event.payload = payload;
        event.correlationId = message.correlationId();
        event.status = status;
        return event;
    }
}
