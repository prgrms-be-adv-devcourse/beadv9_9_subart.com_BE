package com.subart.order.application.event;

import com.subart.common.event.EntitlementGranted;
import com.subart.common.event.EventType;
import com.subart.common.event.PaymentConfirmed;
import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.outbox.OutboxEvent;
import com.subart.order.domain.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

// 다른 서비스에 보낼 이벤트를 outbox_event에 저장한다. Kafka로 보내지는 않는다.
// 상태를 바꾼 트랜잭션에 참여한다(MANDATORY). 상태만 바뀌고 이벤트가 없으면 정산과 content-service가 알 수 없어서, 저장에 실패하면 상태 변경도 취소한다.
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class OutboxEventRecorder {

    private final OutboxEventRepository outboxEvents;
    private final JsonMapper jsonMapper;

    // 결제가 확정됐다. 결제 하나에 이벤트 하나이고 정산이 받는다.
    public void recordPaymentConfirmed(Long paymentId, Instant approvedAt, List<OrderItem> paidItems) {
        List<PaymentConfirmed.Item> items = paidItems.stream()
                .map(item -> new PaymentConfirmed.Item(item.getId(), item.getCreatorId(), item.getPrice()))
                .toList();
        // 결제의 이벤트는 확정 하나뿐이라 순번이 늘 1이다. 환불은 대상이 달라 순번을 따로 센다
        record(EventType.PAYMENT_CONFIRMED, paymentId, 1, paymentId, approvedAt, new PaymentConfirmed(paymentId, approvedAt, items));
    }

    // 이용권이 생겼다. 이용권 하나에 이벤트 하나이고 content-service가 받는다. 이용권을 저장해 id가 생긴 뒤에 부른다.
    public void recordEntitlementGranted(RentalEntitlement entitlement) {
        Long id = entitlement.getId();
        record(EventType.ENTITLEMENT_GRANTED, id, entitlement.getEventSequence(), id, entitlement.getStartsAt(),
                new EntitlementGranted(id, entitlement.getMemberId(), entitlement.getUnitId(), entitlement.getStartsAt(), entitlement.getEndsAt()));
    }

    private void record(EventType type, Long aggregateId, long sequence, Long messageKey, Instant occurredAt, Record payload) {
        outboxEvents.save(OutboxEvent.create(type, aggregateId, sequence, messageKey, jsonMapper.writeValueAsString(payload), occurredAt));
    }
}
