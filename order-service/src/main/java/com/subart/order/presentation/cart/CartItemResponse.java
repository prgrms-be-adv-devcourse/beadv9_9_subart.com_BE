package com.subart.order.presentation.cart;

import com.subart.order.domain.cart.CartItem;

import java.time.Instant;

public record CartItemResponse(Long unitId, Instant createdAt) {

    static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getUnitId(), item.getCreatedAt());
    }
}
