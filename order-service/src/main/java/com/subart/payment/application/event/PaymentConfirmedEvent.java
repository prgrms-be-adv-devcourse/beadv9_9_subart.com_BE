package com.subart.payment.application.event;

import java.time.Instant;

// 회차 결제가 CONFIRMED가 됐다. 충전은 발행하지 않는다
public record PaymentConfirmedEvent(Long paymentId, Long orderId, Instant approvedAt) {
}
