package com.subart.order.domain.order;

public enum OrderItemStatus {
    PENDING,        // 결제 대기
    PAID,           // 결제 확정
    CANCELED,       // 결제되지 않고 끝남
    REFUNDED        // 환불 완료
}
