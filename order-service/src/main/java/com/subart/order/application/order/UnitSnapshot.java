package com.subart.order.application.order;

import java.math.BigDecimal;

// 지금 시점의 회차 판매 정보. 무료 회차는 onSale이 false다.
public record UnitSnapshot(Long unitId, Long creatorId, BigDecimal price, long durationSeconds, boolean onSale) {
}
