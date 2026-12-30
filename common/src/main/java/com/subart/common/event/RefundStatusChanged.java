package com.subart.common.event;

// 주문 항목 하나의 환불이 시작됐거나, 거절됐거나, 끝났다. 시각은 EventMessage의 occurredAt이다
public record RefundStatusChanged(Long refundId, Long paymentId, Long orderItemId, Long creatorId) {

    public RefundStatusChanged {
        if (refundId == null || paymentId == null || orderItemId == null || creatorId == null)
            throw new IllegalArgumentException("환불, 결제, 주문 항목, 창작자는 비울 수 없음");
    }
}
