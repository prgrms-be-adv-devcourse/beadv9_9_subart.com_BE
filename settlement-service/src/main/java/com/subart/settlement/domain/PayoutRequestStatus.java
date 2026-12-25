package com.subart.settlement.domain;

public enum PayoutRequestStatus {
    REQUESTED,      // 지급 요청 생성
    PROCESSING,     // 지급사 처리 중
    UNKNOWN,        // 결과 모름. 다시 보내지 않고 결과를 조회한다
    SUCCEEDED,      // 이체 성공
    FAILED          // 이체 실패
}
