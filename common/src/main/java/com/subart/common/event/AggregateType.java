package com.subart.common.event;

// 이벤트가 생긴 대상의 종류. aggregateId가 무엇의 식별자인지 알려 준다
public enum AggregateType {
    NOVEL_UNIT,             // 회차 (content-service)
    PAYMENT,                // 결제 (order-service)
    REFUND,                 // 환불 (order-service)
    RENTAL_ENTITLEMENT      // 대여 이용권 (order-service)
}
