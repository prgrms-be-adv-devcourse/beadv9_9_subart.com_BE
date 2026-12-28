package com.subart.payment.application.event;

import java.time.Instant;
import java.util.UUID;

// 회차 결제가 CONFIRMED가 됐다. 충전은 발행하지 않는다
public record PaymentConfirmedEvent(UUID paymentId, UUID orderId, Instant approvedAt) {
}
