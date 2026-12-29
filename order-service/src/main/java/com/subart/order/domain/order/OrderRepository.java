package com.subart.order.domain.order;

import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

// 주문 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface OrderRepository {

    // 내 주문의 항목을 주문과 함께 돌려준다. 주문이 없거나 내 주문이 아니면 빈 목록이다.
    List<OrderItem> findItems(UUID orderId, UUID memberId);

    // 내 주문을 최신순으로 한 쪽씩 돌려준다.
    Page<Order> findPage(UUID memberId, int page, int size);

    List<OrderItem> findItemsOf(Collection<UUID> orderIds);

    // 이 회차들 가운데 하나라도 결제 대기로 들어 있는 내 주문을 찾아, 그 주문들의 모든 항목을 주문과 함께 돌려준다.
    List<OrderItem> findItemsOfPendingOrders(UUID memberId, Collection<UUID> unitIds);

    // 이 회차들 가운데 대여 중인 것이 있는지. 환불이 완료되기 전의 항목도 대여 중으로 본다.
    boolean existsRented(UUID memberId, Collection<UUID> unitIds, Instant now);

    // 앞서 바꾼 내용을 먼저 반영한 뒤 새 주문을 넣고, 바로 DB에 반영한다.
    // 같은 회차의 결제 대기 항목이 이미 있으면 ORDER_PAYMENT_IN_PROGRESS를 던진다.
    void save(Order order, List<OrderItem> items);
}
