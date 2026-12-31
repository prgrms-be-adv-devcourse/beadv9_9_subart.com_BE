package com.subart.payment.application.event;

import java.time.Instant;

// 카드 환불에서 열람을 멈췄고 아직 PG를 부르지 않았다. 예치금 환불은 발행하지 않는다
public record RefundRequestedEvent(Long refundId, Long paymentId, Long orderItemId, Instant occurredAt) {
}
