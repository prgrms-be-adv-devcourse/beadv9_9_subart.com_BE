package com.subart.settlement.domain;

public enum AdjustmentStatus {
    OPEN,           // 생성됨. 처리 대기
    OFFSET,         // 정산금에서 상계됨
    PAYABLE,        // 별도 지급 대상 (양수 조정)
    SETTLED,        // 처리 완료
    DISPUTED        // 분쟁 중
}
