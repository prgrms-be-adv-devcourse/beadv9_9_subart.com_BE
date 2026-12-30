package com.subart.settlement.application;

// 환불의 결과. 주문·결제 도메인이 알려 준다
public enum RefundResult {
    SUCCEEDED,  // 환불됐다. 보류한 배분은 무효(VOID)가 된다
    FAILED      // 환불되지 않았다(거절·실패). 보류한 배분은 다시 정산 대상(CALCULATED)이 된다
}
