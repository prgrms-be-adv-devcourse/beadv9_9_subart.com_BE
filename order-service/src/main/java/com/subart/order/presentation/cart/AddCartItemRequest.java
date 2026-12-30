package com.subart.order.presentation.cart;

import jakarta.validation.constraints.NotNull;

public record AddCartItemRequest(@NotNull Long unitId) {
}
