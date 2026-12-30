package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Spring Data가 구현을 만들어 준다. 메서드 이름으로 조회 조건을 정한다
interface AllocationJpaRepository extends JpaRepository<Allocation, UUID> {

    Optional<Allocation> findByOrderItemIdAndCreatorId(UUID orderItemId, UUID creatorId);

    List<Allocation> findByOrderItemIdOrderByIdAsc(UUID orderItemId);

    @Query("select distinct a.creatorId from Allocation a where a.status = :status and a.recognizedAt < :end")
    List<UUID> findCreatorIdsByStatusAndRecognizedAtBefore(@Param("status") AllocationStatus status, @Param("end") Instant end);

    List<Allocation> findByCreatorIdAndStatusAndRecognizedAtBeforeOrderByRecognizedAtAscIdAsc(
        UUID creatorId, AllocationStatus status, Instant end);
}
