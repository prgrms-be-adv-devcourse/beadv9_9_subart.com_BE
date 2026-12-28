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
