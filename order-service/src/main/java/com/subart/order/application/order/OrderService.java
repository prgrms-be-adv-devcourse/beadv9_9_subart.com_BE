package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderRepository;
import com.subart.payment.application.PaymentFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

// 주문 조회와 생성. 생성 절차와 순서의 이유는 docs/order/spec.md 5장에 있다.
@Service
@RequiredArgsConstructor
public class OrderService {

    private final UnitReader unitReader;
    private final OrderRepository orders;
    private final PaymentFacade payments;
    private final TransactionTemplate transaction;

    // 남의 주문이어도 없는 주문과 똑같이 답한다.
    public OrderResult get(UUID memberId, UUID orderId) {
        List<OrderItem> items = orders.findItems(orderId, memberId);
        if (items.isEmpty())
            throw new BusinessException(OrderErrorCode.ORDER_NOT_FOUND);
        return new OrderResult(items.getFirst().getOrder(), items, false);
    }

    public Page<OrderResult> getHistory(UUID memberId, int page, int size) {
        Page<Order> history = orders.findPage(memberId, page, size);
        Map<UUID, List<OrderItem>> itemsByOrder = orders.findItemsOf(history.map(Order::getId).getContent()).stream()
                .collect(Collectors.groupingBy(item -> item.getOrder().getId()));
        return history.map(order -> new OrderResult(order, itemsByOrder.get(order.getId()), false));
    }

    // 회차 조회는 외부 호출이라 트랜잭션 밖에서 한다.
    public OrderResult create(UUID memberId, List<UUID> unitIds) {
        List<UnitSnapshot> units = unitReader.findAll(unitIds).stream()
                .filter(UnitSnapshot::onSale)
                .sorted(Comparator.comparing(UnitSnapshot::unitId))     // 두 요청이 같은 순서로 넣어야 교착이 생기지 않는다
                .toList();
        if (units.size() != unitIds.size())
            throw new BusinessException(OrderErrorCode.UNIT_NOT_FOR_SALE);

        try {
            return transaction.execute(status -> place(memberId, units));
        } catch (BusinessException e) {
            if (e.getErrorCode() != OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS)
                throw e;
            // 동시 요청과 겹쳤을 수 있다. 그쪽이 끝난 상태를 보고 새 트랜잭션으로 한 번만 다시 한다.
            return transaction.execute(status -> place(memberId, units));
        }
    }

    private OrderResult place(UUID memberId, List<UnitSnapshot> units) {
        List<UUID> unitIds = units.stream().map(UnitSnapshot::unitId).toList();
        Map<Order, List<OrderItem>> pendingOrders = orders.findItemsOfPendingOrders(memberId, unitIds).stream()
                .collect(Collectors.groupingBy(OrderItem::getOrder, LinkedHashMap::new, Collectors.toList()));

        for (Map.Entry<Order, List<OrderItem>> pending : pendingOrders.entrySet()) {
            if (hasSameUnitsAndPrices(pending.getValue(), units))
                return new OrderResult(pending.getKey(), pending.getValue(), false);
        }
        pendingOrders.forEach(this::replace);

        Order order = Order.create(memberId, units.stream().map(UnitSnapshot::price).toList());
        List<OrderItem> items = units.stream()
                .map(unit -> OrderItem.create(order, unit.unitId(), unit.creatorId(), unit.price(), unit.durationSeconds()))
                .toList();
        orders.save(order, items);
        // 저장한 뒤에 확인한다. 먼저 확인하면 그 사이에 확정된 결제를 놓친다.
        if (orders.existsRented(memberId, unitIds, Instant.now()))
            throw new BusinessException(OrderErrorCode.UNIT_ALREADY_RENTED);
        payments.prepare(order.getId(), memberId, order.getTotalAmount());
        return new OrderResult(order, items, true);
    }

    // 겹치는 결제 대기 주문을 실패로 끝낸다. 결제가 이미 시작됐으면 바꾸지 않고 거절한다.
    private void replace(Order order, List<OrderItem> items) {
        if (!payments.failIfReady(order.getId()))
            throw new BusinessException(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS);
        order.markFailed();
        items.forEach(OrderItem::cancel);
    }

    private static boolean hasSameUnitsAndPrices(List<OrderItem> items, List<UnitSnapshot> units) {
        Map<UUID, UnitSnapshot> unitById = units.stream().collect(Collectors.toMap(UnitSnapshot::unitId, unit -> unit));
        return items.size() == units.size() && items.stream().allMatch(item -> {
            UnitSnapshot unit = unitById.get(item.getUnitId());
            return unit != null && unit.price().compareTo(item.getPrice()) == 0;
        });
    }
}
