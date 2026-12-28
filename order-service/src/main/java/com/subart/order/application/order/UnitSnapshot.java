package com.subart.order.application.order;

import java.math.BigDecimal;
import java.util.UUID;

// 지금 시점의 회차 판매 정보. 무료 회차는 onSale이 false다.
public record UnitSnapshot(UUID unitId, UUID creatorId, BigDecimal price, long durationSeconds, boolean onSale) {
}
