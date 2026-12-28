package com.subart.order.presentation.order;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(@NotEmpty @Size(max = 50) @UniqueElements List<@NotNull UUID> unitIds) {
}
