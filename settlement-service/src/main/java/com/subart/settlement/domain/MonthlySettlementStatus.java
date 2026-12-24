package com.subart.settlement.domain;

public enum MonthlySettlementStatus {
    DRAFT,          // 집계 중. 포함 항목을 바꿀 수 있음
    READY,          // 확정. 금액과 포함 항목 변경 불가
    PROCESSING,     // 지급 진행 중
    PAID,           // 지급 완료
    HELD            // 보류
}
