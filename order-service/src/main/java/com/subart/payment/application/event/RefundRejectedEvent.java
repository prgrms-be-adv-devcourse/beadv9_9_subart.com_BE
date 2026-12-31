package com.subart.payment.application.event;

import java.time.Instant;

// PG가 환불을 거절했다. 이미 읽어서 거절된 환불은 발행하지 않는다
public record RefundRejectedEvent(Long refundId, Long paymentId, Long orderItemId, Instant occurredAt) {
}
