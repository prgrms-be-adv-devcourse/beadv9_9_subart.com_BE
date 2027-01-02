package com.subart.order.presentation.order;

import com.subart.common.order.OrderLimits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;

import java.util.List;

public record RefundRequest(@NotEmpty @Size(max = OrderLimits.MAX_UNITS) @UniqueElements List<@NotNull Long> orderItemIds) {
}
