package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.entitlement.RentalEntitlementRepository;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderRepository;
import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.RefundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// 독자의 환불 요청을 받아 확인하고 결제에 맡긴다. 환불이 끝난 결과를 주문에 반영하는 일은 여기서 하지 않는다(이슈 212).
// 이름에 Order를 붙인 것은 결제의 RefundService와 빈 이름이 겹치지 않게 하려는 것이다.
@Service
@RequiredArgsConstructor
public class OrderRefundService {

    private final OrderRepository orders;
    private final RentalEntitlementRepository entitlements;
    private final PaymentFacade payments;

    // 결제가 외부 API를 부르므로 @Transactional을 붙이지 않는다. 묶으면 응답을 기다리는 동안 DB 연결을 붙잡고,
    // 뒤 항목에서 예외가 났을 때 이미 돈을 돌려준 앞 항목의 기록까지 롤백된다.
    // 결제가 예외를 던지면 남은 항목은 요청하지 않고 그대로 던진다. 앞 항목의 환불은 남는다.
    public List<ItemRefund> request(Long memberId, Long orderId, List<Long> orderItemIds) {
        Order order = orders.find(orderId, memberId)
                .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
        List<OrderItem> items = order.getRefundableItems(orderItemIds, Instant.now());
        Map<Long, Long> entitlementIds = findEntitlementIds(orderItemIds);

        List<ItemRefund> refunds = new ArrayList<>();
        for (OrderItem item : items) {
            RefundResult result = payments.requestRefund(orderId, item.getId(), entitlementIds.get(item.getId()), memberId, item.getPrice());
            refunds.add(new ItemRefund(item.getId(), item.getPrice(), result));
        }
        return refunds;
    }

    // 주문 항목마다 이용권의 ID. 하나라도 없으면 어떤 항목도 환불을 시작하지 않는다.
    private Map<Long, Long> findEntitlementIds(List<Long> orderItemIds) {
        Map<Long, Long> entitlementIds = entitlements.findByOrderItemIds(orderItemIds).stream()
                .collect(Collectors.toMap(RentalEntitlement::getOrderItemId, RentalEntitlement::getId));
        if (entitlementIds.size() != orderItemIds.size())
            throw new IllegalStateException("결제된 주문 항목에 이용권이 없음: 항목 " + orderItemIds + ", 이용권 " + entitlementIds);
        return entitlementIds;
    }
}
