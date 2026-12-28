package com.subart.order.presentation.cart;

import com.subart.order.domain.cart.CartItem;

import java.time.Instant;
import java.util.UUID;

public record CartItemResponse(UUID unitId, Instant createdAt) {

    static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getUnitId(), item.getCreatedAt());
    }
}
