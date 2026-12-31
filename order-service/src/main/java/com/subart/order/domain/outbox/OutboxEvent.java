package com.subart.order.domain.outbox;

import com.subart.common.event.AggregateType;
import com.subart.common.event.EventType;
import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// 다른 서비스에 보낼 이벤트 하나. 상태 변경과 같은 트랜잭션에서 저장하고, 보내는 것은 커밋한 뒤에 따로 한다
@Entity
@Table(name = "outbox_event")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent {

    private static final int MAX_ERROR_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 보내는 순서

    @Column(nullable = false, updatable = false)
    private UUID eventId;                   // 다시 보내도 같다. 받는 쪽은 이 값으로 중복을 거른다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private EventType eventType;            // 토픽도 이 값으로 정해진다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private AggregateType aggregateType;

    @Column(nullable = false, updatable = false)
    private Long aggregateId;               // 결제, 환불, 이용권의 식별자

    @Column(nullable = false, updatable = false)
    private long aggregateSeq;              // 그 대상에서 몇 번째 이벤트인지. 1부터 센다

    @Column(nullable = false, updatable = false)
    private Long messageKey;                // Kafka 키. 키가 같은 이벤트끼리 보낸 순서대로 읽힌다

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String payload;                 // 이벤트 본문(JSON). 모양은 eventType의 payloadType이다

    @Column(nullable = false, updatable = false)
    private Instant occurredAt;             // 일이 일어난 시각. 저장한 시각이 아니다

    @Column(nullable = false)
    private int attemptCount;               // 보내지 못한 횟수

    @Column(length = MAX_ERROR_LENGTH)
    private String lastError;               // 마지막으로 보내지 못한 이유

    private Instant failedAt;               // 메시지 자체의 문제로 보내기를 멈춘 시각. 비우면 다시 보낸다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 저장한 시각

    private Instant publishedAt;            // 보낸 시각. 비어 있으면 아직 보내지 않았다

    public static OutboxEvent create(EventType eventType, Long aggregateId, long aggregateSeq, Long messageKey, String payload, Instant occurredAt) {
        if (eventType == null || aggregateId == null || messageKey == null || payload == null || occurredAt == null)
            throw new IllegalArgumentException("이벤트의 종류, 대상, Kafka 키, 본문, 발생 시각은 필수");
        if (aggregateSeq < 1)
            throw new IllegalArgumentException("이벤트 순번은 1부터 시작함: " + aggregateSeq);

        OutboxEvent event = new OutboxEvent();
        event.eventId = UuidV7.generate();
        event.eventType = eventType;
        event.aggregateType = eventType.aggregateType();
        event.aggregateId = aggregateId;
        event.aggregateSeq = aggregateSeq;
        event.messageKey = messageKey;
        event.payload = payload;
        event.occurredAt = occurredAt;
        return event;
    }

    // Kafka가 받았다고 답했다
    public void markPublished(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    // 보내지 못했지만 다음 차례에 다시 보낸다. Kafka가 멈춘 것처럼 이벤트의 잘못이 아닐 때다
    public void recordFailure(String error) {
        attemptCount++;
        lastError = error.length() > MAX_ERROR_LENGTH ? error.substring(0, MAX_ERROR_LENGTH) : error;
    }

    // 이벤트 자체의 문제라 다시 보내도 실패한다. 사람이 원인을 고치고 failedAt을 비울 때까지 보내지 않는다
    public void markFailed(String error, Instant failedAt) {
        recordFailure(error);
        this.failedAt = failedAt;
    }

    public boolean isFailed() {
        return failedAt != null;
    }
}
