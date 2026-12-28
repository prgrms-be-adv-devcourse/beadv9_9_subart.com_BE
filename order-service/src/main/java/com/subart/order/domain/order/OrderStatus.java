package com.subart.order.domain.order;

public enum OrderStatus {
    PENDING,        // 결제 대기
    PAID,           // 결제 확정. 항목을 환불해도 유지한다
    FAILED          // 결제 거절, 만료, 새 주문으로 교체
}
