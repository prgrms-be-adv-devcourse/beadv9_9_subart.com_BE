package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.order.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface OrderJpaRepository extends JpaRepository<Order, UUID> {

    Page<Order> findByMemberId(UUID memberId, Pageable pageable);
}
