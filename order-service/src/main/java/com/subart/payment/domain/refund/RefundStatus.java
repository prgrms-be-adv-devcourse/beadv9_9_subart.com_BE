package com.subart.payment.domain.refund;

public enum RefundStatus {
    REQUESTED,      // 환불을 시작했다. 열람 정지나 PG의 답을 기다리는 중이다
    UNKNOWN,        // PG가 답하지 않아 결과를 확인하는 중이다
    COMPLETED,      // 돈을 돌려줬다
    FAILED          // 이미 읽었거나 PG가 거절했다. 돈은 움직이지 않았다
}
