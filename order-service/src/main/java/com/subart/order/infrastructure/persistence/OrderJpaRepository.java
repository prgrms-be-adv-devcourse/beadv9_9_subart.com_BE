package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.order.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface OrderJpaRepository extends JpaRepository<Order, UUID> {

    Page<Order> findByMemberId(UUID memberId, Pageable pageable);

    @Query("select o from Order o join fetch o.items where o.id = :orderId and o.memberId = :memberId")
    Optional<Order> findWithItems(@Param("orderId") UUID orderId, @Param("memberId") UUID memberId);

    @Query("select o from Order o join fetch o.items where o.id = :orderId")
    Optional<Order> findWithItems(@Param("orderId") UUID orderId);

    @Query("select o from Order o join fetch o.items where o in :orders")
    List<Order> findWithItems(@Param("orders") List<Order> orders);

    @Query("""
            select o from Order o join fetch o.items
            where o.id in (select p.order.id from OrderItem p
                           where p.memberId = :memberId and p.unitId in :unitIds and p.status = PENDING)
            order by o.id
            """)
    List<Order> findPendingOrders(@Param("memberId") UUID memberId, @Param("unitIds") Collection<UUID> unitIds);

    @Query("""
            select count(i) > 0 from OrderItem i
            where i.memberId = :memberId and i.unitId in :unitIds and i.status = PAID and i.endsAt > :now
            """)
    boolean existsRented(@Param("memberId") UUID memberId, @Param("unitIds") Collection<UUID> unitIds, @Param("now") Instant now);
}
