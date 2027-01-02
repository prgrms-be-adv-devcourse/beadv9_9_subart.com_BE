package com.subart.order.application.order;

import com.subart.payment.application.RefundResult;

import java.math.BigDecimal;

// 주문 항목 하나의 환불을 결제에 요청한 결과. amount는 돌려줄 금액이고 항목의 가격과 같다.
public record ItemRefund(Long orderItemId, BigDecimal amount, RefundResult result) {
}
