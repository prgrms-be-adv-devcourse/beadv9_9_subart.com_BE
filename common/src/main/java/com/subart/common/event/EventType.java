package com.subart.common.event;

import java.util.Arrays;
import java.util.Optional;

// 이벤트의 종류. 종류마다 토픽, 대상, 본문이 하나로 정해진다
public enum EventType {

    NOVEL_UNIT_HIDDEN(EventTopics.NOVEL_UNIT, AggregateType.NOVEL_UNIT, NovelUnitStatusChanged.class),                // 작가가 회차를 내렸다
    NOVEL_UNIT_TAKEN_DOWN(EventTopics.NOVEL_UNIT, AggregateType.NOVEL_UNIT, NovelUnitStatusChanged.class),            // 운영자가 회차를 중단했다
    NOVEL_UNIT_RESTORED(EventTopics.NOVEL_UNIT, AggregateType.NOVEL_UNIT, NovelUnitStatusChanged.class),              // 내린 회차를 다시 공개했다

    PAYMENT_CONFIRMED(EventTopics.PAYMENT, AggregateType.PAYMENT, PaymentConfirmed.class),                            // 회차 결제가 확정됐다
    REFUND_REQUESTED(EventTopics.PAYMENT, AggregateType.REFUND, RefundStatusChanged.class),                           // 카드 환불을 시작했다. 지급을 멈춘다
    REFUND_REJECTED(EventTopics.PAYMENT, AggregateType.REFUND, RefundStatusChanged.class),                            // PG가 환불을 거절했다. 다시 지급한다
    REFUND_COMPLETED(EventTopics.PAYMENT, AggregateType.REFUND, RefundStatusChanged.class),                           // 환불이 끝났다. 정산에서 뺀다

    ENTITLEMENT_GRANTED(EventTopics.ENTITLEMENT, AggregateType.RENTAL_ENTITLEMENT, EntitlementGranted.class),         // 이용권이 생겼다
    ENTITLEMENT_RESTORED(EventTopics.ENTITLEMENT, AggregateType.RENTAL_ENTITLEMENT, EntitlementStatusChanged.class),  // PG가 환불을 거절해 되돌렸다
    ENTITLEMENT_REVOKED(EventTopics.ENTITLEMENT, AggregateType.RENTAL_ENTITLEMENT, EntitlementStatusChanged.class);   // 이용권을 회수했다

    private final String topic;
    private final AggregateType aggregateType;
    private final Class<? extends Record> payloadType;

    EventType(String topic, AggregateType aggregateType, Class<? extends Record> payloadType) {
        this.topic = topic;
        this.aggregateType = aggregateType;
        this.payloadType = payloadType;
    }

    public String topic() {
        return topic;
    }

    public AggregateType aggregateType() {
        return aggregateType;
    }

    public Class<? extends Record> payloadType() {
        return payloadType;
    }

    // 모르는 종류면 비어 있다. 보내는 쪽이 종류를 먼저 늘릴 수 있으므로 오류로 보지 않고 넘어간다
    public static Optional<EventType> find(String name) {
        return Arrays.stream(values()).filter(type -> type.name().equals(name)).findFirst();
    }
}
