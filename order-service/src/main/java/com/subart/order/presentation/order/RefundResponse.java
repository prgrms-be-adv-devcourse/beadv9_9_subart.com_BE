package com.subart.order.presentation.order;

import com.subart.order.application.order.ItemRefund;
import com.subart.payment.domain.refund.RefundStatus;

import java.math.BigDecimal;
import java.util.List;

// 요청한 순서대로 항목마다 하나씩 담는다.
public record RefundResponse(List<Item> refunds) {

    public record Item(Long refundId, Long orderItemId, BigDecimal amount, RefundStatus status) {

        static Item from(ItemRefund refund) {
            return new Item(refund.result().refundId(), refund.orderItemId(), refund.amount(), refund.result().status());
        }
    }

    static RefundResponse from(List<ItemRefund> refunds) {
        return new RefundResponse(refunds.stream().map(Item::from).toList());
    }
}
