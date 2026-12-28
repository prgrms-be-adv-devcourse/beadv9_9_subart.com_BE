package com.subart.order.application.order;

import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;

import java.util.List;

// created가 false면 새로 만들지 않고 이미 있던 결제 대기 주문을 돌려준 것이다.
public record OrderResult(Order order, List<OrderItem> items, boolean created) {
}
