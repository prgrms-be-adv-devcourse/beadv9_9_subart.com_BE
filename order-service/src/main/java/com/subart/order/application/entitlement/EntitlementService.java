package com.subart.order.application.entitlement;

import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.entitlement.RentalEntitlementRepository;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderItemStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// 대여 이용권을 만든다.
//
// 쓰는 곳: 결제 확정(PaymentConfirmedEvent)을 받는 주문의 리스너. 리스너는 주문 쪽 구현 순서 4단계에서 만든다.
//   1. 리스너가 주문과 주문 항목을 PAID로 바꾼다.
//   2. 같은 리스너가 grant(PAID로 바꾼 항목들, 이벤트의 approvedAt)를 부른다.
//      grant는 넘겨받은 항목의 status를 본다. UPDATE 문으로 바꿨다면 바꾼 뒤에 다시 읽은 항목을 넘긴다.
// 이 클래스에는 @EventListener를 붙이지 않는다. 항목을 PAID로 바꾸는 리스너와 따로 받으면 어느 쪽이 먼저 불릴지 정해지지 않는다.
// 결제가 실패했을 때의 처리는 여기에 없다. 이용권은 PAID인 항목에만 만들므로 실패한 결제에는 지울 이용권이 없다.
@Service
@RequiredArgsConstructor
public class EntitlementService {

    private final RentalEntitlementRepository entitlementRepository;

    // 결제가 확정된 주문 항목마다 이용권을 하나 만든다. 이미 있는 항목은 건너뛴다.
    // 부르는 쪽이 지킬 것:
    // - 주문 항목을 PAID로 바꾼 뒤에 부른다.
    // - paidAt에는 결제의 승인 시각(PaymentConfirmedEvent의 approvedAt)을 그대로 넘긴다.
    //   주문 항목의 ends_at을 계산한 값과 같아야 이용권의 끝과 주문 항목의 끝이 같다.
    // - 결제 확정과 함께 저장되거나 함께 취소돼야 해서, 부르는 쪽의 트랜잭션이 없으면 실패한다(MANDATORY).
    @Transactional(propagation = Propagation.MANDATORY)
    public void grant(List<OrderItem> paidItems, Instant paidAt) {
        if (paidItems.isEmpty())
            throw new IllegalArgumentException("이용권을 만들 주문 항목이 없음");

        List<UUID> itemIds = paidItems.stream().map(OrderItem::getId).toList();
        Set<UUID> grantedIds = entitlementRepository.findGrantedOrderItemIds(itemIds);

        List<RentalEntitlement> created = new ArrayList<>();
        for (OrderItem item : paidItems) {
            if (item.getStatus() != OrderItemStatus.PAID)
                throw new IllegalStateException("결제가 확정되지 않은 주문 항목");
            if (grantedIds.contains(item.getId()))
                continue;
            created.add(RentalEntitlement.create(item.getId(), item.getMemberId(), item.getUnitId(), paidAt, item.getDurationSeconds()));
        }
        entitlementRepository.saveAll(created);
    }
}
