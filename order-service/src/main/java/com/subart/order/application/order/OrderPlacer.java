package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderLine;
import com.subart.order.domain.order.OrderRepository;
import com.subart.payment.application.PaymentFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

// 주문 생성에서 트랜잭션으로 묶는 부분. OrderService.create()가 회차를 조회하고 판매 여부를 확인한 뒤에 부른다.
// OrderService에 합치지 않는다. 같은 클래스 안에서 부르면 @Transactional이 적용되지 않는데, 오류도 나지 않는다.
@Component
@RequiredArgsConstructor
class OrderPlacer {

    private final OrderRepository orders;
    private final PaymentFacade payments;

    // 기존 주문의 취소와 새 주문의 저장은 한 트랜잭션에서 한다.
    // 나누면 새 주문이 거절됐을 때 기존 주문만 취소돼, 독자가 결제하려던 주문을 잃는다.
    @Transactional
    public OrderResult place(Long memberId, List<OrderLine> lines) {
        List<Long> unitIds = lines.stream().map(OrderLine::unitId).toList();
        List<Order> pendingOrders = orders.findPendingOrders(memberId, unitIds);
        for (Order pending : pendingOrders) {
            if (pending.hasSameUnitsAndPrices(lines))
                return new OrderResult(pending, false);
        }
        pendingOrders.forEach(this::failPendingOrder);

        Order order = Order.create(memberId, lines);
        orders.save(order);
        // 저장한 뒤에 확인한다. 먼저 확인하면 그 사이에 확정된 결제를 놓친다.
        if (orders.existsRented(memberId, unitIds, Instant.now()))
            throw new BusinessException(OrderErrorCode.UNIT_ALREADY_RENTED);
        payments.prepare(order.getId(), memberId, order.getTotalAmount());
        return new OrderResult(order, true);
    }

    // 겹치는 결제 대기 주문을 실패로 끝낸다. 결제가 이미 시작됐으면 바꾸지 않고 거절한다.
    private void failPendingOrder(Order order) {
        if (!payments.failIfReady(order.getId()))
            throw new BusinessException(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS);
        order.markFailed();
    }
}
