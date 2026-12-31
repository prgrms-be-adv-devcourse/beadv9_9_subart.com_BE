package com.subart.payment.application.event;

import java.time.Instant;

// 환불이 COMPLETED가 됐다. 카드와 예치금 모두 발행한다
public record RefundCompletedEvent(Long refundId, Long paymentId, Long orderItemId, Instant occurredAt) {
}
