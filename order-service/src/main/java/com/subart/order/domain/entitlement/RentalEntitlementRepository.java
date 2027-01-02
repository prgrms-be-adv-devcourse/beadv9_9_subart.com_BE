package com.subart.order.domain.entitlement;

import java.util.List;
import java.util.Set;

// 대여 이용권 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface RentalEntitlementRepository {

    // 이 주문 항목들 가운데 이용권이 이미 있는 항목의 ID를 돌려준다.
    Set<Long> findGrantedOrderItemIds(List<Long> orderItemIds);

    List<RentalEntitlement> findByOrderItemIds(List<Long> orderItemIds);

    void saveAll(List<RentalEntitlement> entitlements);
}
