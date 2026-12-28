package com.subart.order.presentation.cart;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddCartItemRequest(@NotNull UUID unitId) {
}
