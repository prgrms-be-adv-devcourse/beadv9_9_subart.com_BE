package com.subart.order.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderItem;
import com.subart.order.domain.order.OrderRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

// domain의 OrderRepository를 구현한다. 넣는 순서와 flush 시점이 중요해서 EntityManager를 직접 쓴다.
@Repository
@RequiredArgsConstructor
class OrderRepositoryAdapter implements OrderRepository {

    private static final String PENDING_UNIQUE = "uq_order_item_member_unit_pending";

    private final EntityManager entityManager;
    private final OrderJpaRepository jpaRepository;

    @Override
    public List<OrderItem> findItems(UUID orderId, UUID memberId) {
        return entityManager.createQuery("""
                        select i from OrderItem i join fetch i.order o
                        where o.id = :orderId and o.memberId = :memberId
                        order by i.unitId
                        """, OrderItem.class)
                .setParameter("orderId", orderId)
                .setParameter("memberId", memberId)
                .getResultList();
    }

    @Override
    public Page<Order> findPage(UUID memberId, int page, int size) {
        return jpaRepository.findByMemberId(memberId, PageRequest.of(page, size, Sort.by("createdAt", "id").descending()));
    }

    @Override
    public List<OrderItem> findItemsOf(Collection<UUID> orderIds) {
        return entityManager.createQuery("select i from OrderItem i where i.order.id in :orderIds order by i.unitId", OrderItem.class)
                .setParameter("orderIds", orderIds)
                .getResultList();
    }

    @Override
    public List<OrderItem> findItemsOfPendingOrders(UUID memberId, Collection<UUID> unitIds) {
        return entityManager.createQuery("""
                        select i from OrderItem i join fetch i.order o
                        where o.id in (select p.order.id from OrderItem p
                                       where p.memberId = :memberId and p.unitId in :unitIds and p.status = PENDING)
                        order by o.id, i.unitId
                        """, OrderItem.class)
                .setParameter("memberId", memberId)
                .setParameter("unitIds", unitIds)
                .getResultList();
    }

    @Override
    public boolean existsRented(UUID memberId, Collection<UUID> unitIds, Instant now) {
        return entityManager.createQuery("""
                        select count(i) > 0 from OrderItem i
                        where i.memberId = :memberId and i.unitId in :unitIds and i.status = PAID and i.endsAt > :now
                        """, Boolean.class)
                .setParameter("memberId", memberId)
                .setParameter("unitIds", unitIds)
                .setParameter("now", now)
                .getSingleResult();
    }

    @Override
    public void save(Order order, List<OrderItem> items) {
        // Hibernate는 한 번의 flush에서 INSERT를 UPDATE보다 먼저 보낸다. 취소한 항목을 먼저 반영해야 유니크에 걸리지 않는다.
        entityManager.flush();
        try {
            entityManager.persist(order);
            items.forEach(entityManager::persist);
            entityManager.flush();
        } catch (ConstraintViolationException e) {
            if (PENDING_UNIQUE.equalsIgnoreCase(e.getConstraintName()))
                throw new BusinessException(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS);
            throw e;
        }
    }
}
