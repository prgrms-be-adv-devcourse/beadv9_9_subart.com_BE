package com.subart.settlement.domain;

public enum AllocationStatus {
    CALCULATED,     // 배분 계산됨. 월 정산 편입 대상
    HELD,           // 지급 보류
    BATCHED,        // 월 정산서에 편입됨
    SETTLED,        // 지급 완료
    VOID            // 환불로 무효
}
