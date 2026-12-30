package com.subart.order.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.order.Order;
import com.subart.order.domain.order.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

// domain의 OrderRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class OrderRepositoryAdapter implements OrderRepository {

    private static final String PENDING_UNIQUE = "uq_order_item_member_unit_pending";

    private final OrderJpaRepository jpaRepository;

    @Override
    public Optional<Order> find(UUID orderId, UUID memberId) {
        return jpaRepository.findWithItems(orderId, memberId);
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return jpaRepository.findWithItems(orderId);
    }

    // 쪽을 먼저 나누고 그 쪽의 항목을 한 번에 읽는다. 함께 읽으면 Hibernate가 전체를 메모리에 올려 쪽을 나눈다.
    @Override
    public Page<Order> findPage(UUID memberId, int page, int size) {
        Page<Order> found = jpaRepository.findByMemberId(memberId, PageRequest.of(page, size, Sort.by("createdAt", "id").descending()));
        if (found.isEmpty())
            return found;
        Map<UUID, Order> withItems = jpaRepository.findWithItems(found.getContent()).stream()
                .collect(Collectors.toMap(Order::getId, order -> order));
        return found.map(order -> withItems.get(order.getId()));
    }

    @Override
    public List<Order> findPendingOrders(UUID memberId, Collection<UUID> unitIds) {
        return jpaRepository.findPendingOrders(memberId, unitIds);
    }

    @Override
    public boolean existsRented(UUID memberId, Collection<UUID> unitIds, Instant now) {
        return jpaRepository.existsRented(memberId, unitIds, now);
    }

    @Override
    public void save(Order order) {
        // Hibernate는 한 번의 flush에서 INSERT를 UPDATE보다 먼저 보낸다. 취소한 항목을 먼저 반영해야 유니크에 걸리지 않는다.
        jpaRepository.flush();
        try {
            jpaRepository.saveAndFlush(order);
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && PENDING_UNIQUE.equalsIgnoreCase(violation.getConstraintName()))
                throw new BusinessException(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS);
            throw e;
        }
    }
}
