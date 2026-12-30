package com.subart.payment.application.event;

import java.util.UUID;

// 회차 결제가 거절되거나 만료됐다. 충전은 발행하지 않는다
public record PaymentFailedEvent(UUID paymentId, Long orderId) {
}
