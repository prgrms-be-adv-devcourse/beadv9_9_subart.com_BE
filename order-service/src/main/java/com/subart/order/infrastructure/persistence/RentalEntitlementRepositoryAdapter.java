package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.entitlement.RentalEntitlement;
import com.subart.order.domain.entitlement.RentalEntitlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

// domain의 RentalEntitlementRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class RentalEntitlementRepositoryAdapter implements RentalEntitlementRepository {

    private final RentalEntitlementJpaRepository jpaRepository;

    @Override
    public Set<Long> findGrantedOrderItemIds(List<Long> orderItemIds) {
        return jpaRepository.findOrderItemIdsIn(orderItemIds);
    }

    @Override
    public List<RentalEntitlement> findByOrderItemIds(List<Long> orderItemIds) {
        return jpaRepository.findByOrderItemIdIn(orderItemIds);
    }

    @Override
    public void saveAll(List<RentalEntitlement> entitlements) {
        jpaRepository.saveAll(entitlements);
    }
}
