package com.subart.payment.application.event;

import java.time.Instant;
import java.util.UUID;

// 카드 환불에서 열람을 멈췄고 아직 PG를 부르지 않았다. 예치금 환불은 발행하지 않는다
public record RefundRequestedEvent(UUID refundId, UUID paymentId, UUID orderItemId, Instant occurredAt) {
}
