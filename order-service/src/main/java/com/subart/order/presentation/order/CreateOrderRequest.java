package com.subart.order.presentation.order;

import com.subart.order.domain.order.Order;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(@NotEmpty @Size(max = Order.MAX_ITEMS) @UniqueElements List<@NotNull UUID> unitIds) {
}
