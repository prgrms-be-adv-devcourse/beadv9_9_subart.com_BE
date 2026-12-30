package com.subart.order.presentation.order;

import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderItemStatus;
import com.subart.order.domain.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(Long orderId, String orderNo, OrderStatus status, BigDecimal totalAmount, Instant createdAt, List<Item> items) {

    public record Item(Long orderItemId, Long unitId, BigDecimal price, OrderItemStatus status, Instant rentalEndsAt) {

        static Item from(OrderItem item) {
            return new Item(item.getId(), item.getUnitId(), item.getPrice(), item.getStatus(), item.getEndsAt());
        }
    }

    static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getOrderNo(), order.getStatus(), order.getTotalAmount(), order.getCreatedAt(),
                order.getItems().stream().map(Item::from).toList());
    }
}
