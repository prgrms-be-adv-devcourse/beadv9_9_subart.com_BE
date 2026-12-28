package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.Allocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

// Spring Data가 구현을 만들어 준다. 메서드 이름으로 조회 조건을 정한다
interface AllocationJpaRepository extends JpaRepository<Allocation, UUID> {

    Optional<Allocation> findByOrderItemIdAndCreatorId(UUID orderItemId, UUID creatorId);
}
