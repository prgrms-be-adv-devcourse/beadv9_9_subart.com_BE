package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderLine;
import com.subart.order.domain.order.OrderRepository;
import com.subart.payment.application.PaymentFacade;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

// 주문 조회와 생성. 생성 절차와 순서의 이유는 docs/order/spec.md 5장에 있다.
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final UnitReader unitReader;
    private final OrderRepository orders;
    private final PaymentFacade payments;
    private final TransactionTemplate transaction;

    // 남의 주문이어도 없는 주문과 똑같이 답한다.
    @Transactional(readOnly = true)
    public Order get(Long memberId, Long orderId) {
        return orders.find(orderId, memberId)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Page<Order> getHistory(Long memberId, int page, int size) {
        return orders.findPage(memberId, page, size);
    }

    // 회차 조회는 외부 호출이라 트랜잭션 밖에서 한다.
    public OrderResult create(Long memberId, List<Long> unitIds) {
        List<UnitSnapshot> found = unitReader.findAll(unitIds);
        List<UnitSnapshot> units = found.stream()
                .filter(UnitSnapshot::onSale)
                .sorted(Comparator.comparing(UnitSnapshot::unitId))     // 두 요청이 같은 순서로 넣어야 교착이 생기지 않는다
                .toList();
        if (units.size() != unitIds.size()) {
            // 응답은 이유를 알려 주지 않는다(Q38). 없는 회차인지 팔지 않는 회차인지는 로그로 구분한다.
            log.info("팔 수 없는 회차가 있어 주문을 거절함: 요청 {}, 조회 결과 {}", unitIds, found);
            throw new BusinessException(OrderErrorCode.UNIT_NOT_FOR_SALE);
        }

        List<OrderLine> lines = units.stream()
                .map(unit -> new OrderLine(unit.unitId(), unit.creatorId(), unit.price(), unit.durationSeconds()))
                .toList();
        return transaction.execute(status -> place(memberId, lines));
    }

    // 기존 주문의 취소와 새 주문의 저장은 한 트랜잭션에서 한다.
    // 나누면 새 주문이 거절됐을 때 기존 주문만 취소돼, 독자가 결제하려던 주문을 잃는다.
    private OrderResult place(Long memberId, List<OrderLine> lines) {
        List<Long> unitIds = lines.stream().map(OrderLine::unitId).toList();
        List<Order> pendingOrders = orders.findPendingOrders(memberId, unitIds);
        for (Order pending : pendingOrders) {
            if (pending.hasSameUnitsAndPrices(lines))
                return new OrderResult(pending, false);
        }
        pendingOrders.forEach(this::replace);

        Order order = Order.create(memberId, lines);
        orders.save(order);
        // 저장한 뒤에 확인한다. 먼저 확인하면 그 사이에 확정된 결제를 놓친다.
        if (orders.existsRented(memberId, unitIds, Instant.now()))
            throw new BusinessException(OrderErrorCode.UNIT_ALREADY_RENTED);
        payments.prepare(order.getId(), memberId, order.getTotalAmount());
        return new OrderResult(order, true);
    }

    // 겹치는 결제 대기 주문을 실패로 끝낸다. 결제가 이미 시작됐으면 바꾸지 않고 거절한다.
    private void replace(Order order) {
        if (!payments.failIfReady(order.getId()))
            throw new BusinessException(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS);
        order.markFailed();
    }
}
