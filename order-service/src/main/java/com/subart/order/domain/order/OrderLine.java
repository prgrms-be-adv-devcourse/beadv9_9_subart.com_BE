package com.subart.order.domain.order;

import java.math.BigDecimal;

// 주문할 회차 하나의 주문 시점 값. Order.create가 받아 OrderItem을 만든다.
public record OrderLine(Long unitId, Long creatorId, BigDecimal price, long durationSeconds) {
}
