package com.subart.order.application.order;

import com.subart.order.application.entitlement.EntitlementService;
import com.subart.order.domain.cart.CartItemRepository;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderRepository;
import com.subart.order.domain.order.OrderStatus;
import com.subart.payment.application.event.PaymentConfirmedEvent;
import com.subart.payment.application.event.PaymentFailedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

// 결제가 알린 결과를 주문에 반영한다. 계약은 docs/order/spec.md 7장에 있다.
// 결제의 트랜잭션에 참여해서, 여기서 예외가 나면 결제까지 함께 롤백된다. 비동기나 커밋 뒤 실행으로 바꾸면 돈만 빠지고 주문이 남을 수 있다.
@Component
@RequiredArgsConstructor
class PaymentResultListener {

    private final OrderRepository orders;
    private final EntitlementService entitlements;
    private final CartItemRepository cartItems;

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onConfirmed(PaymentConfirmedEvent event) {
        List<OrderItem> items = findItems(event.orderId());
        Order order = items.getFirst().getOrder();
        if (order.getStatus() == OrderStatus.PAID)      // 같은 이벤트를 다시 받았다
            return;

        order.markPaid();
        items.forEach(item -> item.markPaid(event.approvedAt()));
        entitlements.grant(items, event.approvedAt());
        cartItems.delete(order.getMemberId(), items.stream().map(OrderItem::getUnitId).toList());
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onFailed(PaymentFailedEvent event) {
        List<OrderItem> items = findItems(event.orderId());
        Order order = items.getFirst().getOrder();
        if (order.getStatus() == OrderStatus.FAILED)    // 같은 이벤트를 다시 받았다
            return;

        order.markFailed();
        items.forEach(OrderItem::cancel);
    }

    private List<OrderItem> findItems(UUID orderId) {
        List<OrderItem> items = orders.findItemsOf(List.of(orderId));
        if (items.isEmpty())
            throw new IllegalStateException("결제 결과를 받았지만 주문이 없음: " + orderId);
        return items;
    }
}
