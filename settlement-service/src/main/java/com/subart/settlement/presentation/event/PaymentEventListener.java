package com.subart.settlement.presentation.event;

import com.subart.common.error.BusinessException;
import com.subart.common.event.EventMessage;
import com.subart.common.event.EventTopics;
import com.subart.common.event.EventType;
import com.subart.common.event.PaymentConfirmed;
import com.subart.common.event.RefundStatusChanged;
import com.subart.settlement.application.AllocationCommandService;
import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.application.RefundHoldService;
import com.subart.settlement.application.RefundResult;
import com.subart.settlement.domain.RevenueSourceType;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

// 주문이 보낸 결제 확정과 환불을 받아 배분을 만들고, 멈추고, 무효로 바꾼다. 규칙은 유스케이스가 판단한다.
//
// 처리하지 못한 메시지는 이렇게 나눈다. 구분은 README의 "공통 오류 응답"에 있다.
// - 잠시 뒤 다시 하면 되는 것(RETRY, DB 오류 같은 일시적 실패): order.payment.retry 토픽으로 옮겨 다시 시도한다.
//   제자리에서 다시 시도하지 않는 까닭: 환불이 결제 확정보다 먼저 왔을 때, 환불을 붙잡고 있으면 같은 키의 결제 확정을 영영 읽지 못한다
// - 다시 해도 같은 것(REJECTED, 읽을 수 없는 메시지)과 한도까지 실패한 것: order.payment.dlt 토픽에 남기고 운영자가 확인한다
//
// 이벤트 번호로 중복을 따로 거르지 않는다. 같은 메시지가 다시 와도 배분은 주문 항목마다 하나이고, 환불은 이미 반영한 시각보다 늦지 않으면 바꾸지 않는다
@Component
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    private final AllocationCommandService allocationCommandService;
    private final RefundHoldService refundHoldService;
    private final JsonMapper jsonMapper;

    public PaymentEventListener(AllocationCommandService allocationCommandService,
                                RefundHoldService refundHoldService,
                                JsonMapper jsonMapper) {
        this.allocationCommandService = allocationCommandService;
        this.refundHoldService = refundHoldService;
        this.jsonMapper = jsonMapper;
    }

    // 간격이 늘 같아서 다시 시도할 메시지를 두는 토픽은 하나면 된다(SINGLE_TOPIC)
    @RetryableTopic(
        attempts = "${settlement.payment-event.attempts}",
        backOff = @BackOff(delayString = "${settlement.payment-event.retry-delay-ms}"),
        sameIntervalTopicReuseStrategy = SameIntervalTopicReuseStrategy.SINGLE_TOPIC,
        retryTopicSuffix = EventTopics.RETRY_SUFFIX,
        dltTopicSuffix = EventTopics.DEAD_LETTER_SUFFIX,
        numPartitions = "" + EventTopics.PARTITIONS,
        exclude = RejectedEventException.class)
    @KafkaListener(topics = EventTopics.PAYMENT)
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

    // 끝내 처리하지 못했다. 메시지는 토픽에 남아 있다. 여기 온 환불은 아직 정산에서 빠지지 않았으므로 지급일 전에 사람이 확인해야 한다
    @DltHandler
    public void onDeadLetter(ConsumerRecord<String, String> record,
                             @Header(name = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String reason) {
        log.error("정산에 반영하지 못한 이벤트. 확인이 필요하다: topic={}, partition={}, offset={}, key={}, 원인={}",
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
            case PAYMENT_CONFIRMED -> allocate(payload(message, PaymentConfirmed.class));
            case REFUND_REQUESTED -> {
                RefundStatusChanged refund = payload(message, RefundStatusChanged.class);
                refundHoldService.hold(refund.orderItemId(), refund.paymentId(), refund.refundId(), message.occurredAt());
            }
            case REFUND_COMPLETED -> release(message, RefundResult.SUCCEEDED);
            case REFUND_REJECTED -> release(message, RefundResult.FAILED);
            default -> log.info("정산이 쓰지 않는 이벤트라 넘어간다: {} {}", type, message.eventId());
        }
    }

    // 회차마다 배분을 하나씩 만든다. 가운데서 실패해 처음부터 다시 해도 이미 만든 배분은 그대로다.
    // 매출 유형은 이벤트에 없어 RENTAL_SALE로 채운다(#161). 매출 종류가 늘어나면 주문에 항목 추가를 요청한다
    private void allocate(PaymentConfirmed payment) {
        for (PaymentConfirmed.Item item : payment.items()) {
            allocationCommandService.create(new CreateAllocationCommand(
                item.orderItemId(), item.creatorId(), RevenueSourceType.RENTAL_SALE, item.price(), payment.approvedAt()));
        }
    }

    private void release(EventMessage<JsonNode> message, RefundResult result) {
        RefundStatusChanged refund = payload(message, RefundStatusChanged.class);
        refundHoldService.release(refund.orderItemId(), refund.paymentId(), refund.refundId(), result, message.occurredAt());
    }

    // JSON이 아니거나 필수 값이 빠진 메시지는 다시 읽어도 같다
    private EventMessage<JsonNode> read(String json) {
        try {
            return jsonMapper.readValue(json, new TypeReference<>() { });
        } catch (JacksonException e) {
            throw new RejectedEventException("읽을 수 없는 메시지", e);
        }
    }

    private <T> T payload(EventMessage<JsonNode> message, Class<T> type) {
        try {
            return jsonMapper.treeToValue(message.payload(), type);
        } catch (JacksonException e) {
            throw new RejectedEventException("본문을 읽을 수 없음: " + message.eventType() + " " + message.eventId(), e);
        }
    }
}
