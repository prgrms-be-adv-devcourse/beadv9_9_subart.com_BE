package com.subart.settlement.application;

import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

// 월 정산서 한 건의 내용. 항목은 개수만 싣는다
public record MonthlySettlementInfo(
    UUID id,
    UUID creatorId,
    LocalDate periodStartDate,
    LocalDate periodEndDateExclusive,
    LocalDate scheduledPayoutDate,
    BigDecimal totalAmount,
    int itemCount,
    MonthlySettlementStatus status
) {

    // 항목이 지연 로딩이라 트랜잭션 안에서 불러야 한다
    public static MonthlySettlementInfo from(MonthlySettlement settlement) {
        return new MonthlySettlementInfo(
            settlement.getId(),
            settlement.getCreatorId(),
            settlement.getPeriodStartDate(),
            settlement.getPeriodEndDateExclusive(),
            settlement.getScheduledPayoutDate(),
            settlement.getTotalAmount(),
            settlement.getItems().size(),
            settlement.getStatus());
    }
}
