package com.subart.settlement.application;

import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.PayoutRequest;
import com.subart.settlement.domain.PayoutRequestStatus;

import java.math.BigDecimal;
import java.util.UUID;

// 정산서 한 건의 지급 처리 결과. 0원 정산서는 지급 요청이 없어 payoutRequest로 시작하는 값이 null이다
public record PayoutInfo(
    UUID settlementId,
    UUID creatorId,
    BigDecimal amount,
    MonthlySettlementStatus settlementStatus,
    UUID payoutRequestId,
    PayoutRequestStatus payoutRequestStatus,
    String providerTransferId
) {

    public static PayoutInfo of(MonthlySettlement settlement, PayoutRequest request) {
        return new PayoutInfo(
            settlement.getId(),
            settlement.getCreatorId(),
            settlement.getTotalAmount(),
            settlement.getStatus(),
            request == null ? null : request.getId(),
            request == null ? null : request.getStatus(),
            request == null ? null : request.getProviderTransferId());
    }
}
