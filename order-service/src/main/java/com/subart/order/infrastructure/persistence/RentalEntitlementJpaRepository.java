package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.entitlement.RentalEntitlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface RentalEntitlementJpaRepository extends JpaRepository<RentalEntitlement, UUID> {

    @Query("select e.orderItemId from RentalEntitlement e where e.orderItemId in :orderItemIds")
    Set<UUID> findOrderItemIdsIn(@Param("orderItemIds") List<UUID> orderItemIds);
}
