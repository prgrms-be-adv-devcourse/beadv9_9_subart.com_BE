package com.subart.settlement.application;

import com.subart.settlement.domain.RevenueSourceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 확정된 매출 한 건(주문 항목 하나, 창작자 한 명)을 배분해 달라는 요청
public record CreateAllocationCommand(
    UUID orderItemId,
    UUID creatorId,
    RevenueSourceType revenueSourceType,
    BigDecimal basisAmount,     // 배분 기준액
    Instant recognizedAt        // 매출 인식 시각(결제 승인 시각)
) {
}
