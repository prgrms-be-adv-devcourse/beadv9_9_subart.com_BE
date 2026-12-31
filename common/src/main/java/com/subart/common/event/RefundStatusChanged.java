package com.subart.common.event;

// 주문 항목 하나의 환불이 시작됐거나, 거절됐거나, 끝났다. 시각은 EventMessage의 occurredAt이다.
// creatorId는 없을 수 있다. 정산은 orderItemId로 배분을 찾는다
public record RefundStatusChanged(Long refundId, Long paymentId, Long orderItemId, Long creatorId) {

    public RefundStatusChanged {
        if (refundId == null || paymentId == null || orderItemId == null)
            throw new IllegalArgumentException("환불, 결제, 주문 항목은 비울 수 없음");
    }
}
