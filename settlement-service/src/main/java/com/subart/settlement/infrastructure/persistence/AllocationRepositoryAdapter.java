package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.AllocationStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// domain의 AllocationRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다
@Repository
class AllocationRepositoryAdapter implements AllocationRepository {

    private final AllocationJpaRepository jpaRepository;

    AllocationRepositoryAdapter(AllocationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Allocation> findByOrderItemIdAndCreatorId(Long orderItemId, Long creatorId) {
        return jpaRepository.findByOrderItemIdAndCreatorId(orderItemId, creatorId);
    }

    @Override
    public List<Allocation> findByOrderItemId(Long orderItemId) {
        return jpaRepository.findByOrderItemIdOrderByIdAsc(orderItemId);
    }

    @Override
    public List<Long> findCreatorIdsWithCalculatedBefore(Instant end) {
        return jpaRepository.findCreatorIdsByStatusAndRecognizedAtBefore(AllocationStatus.CALCULATED, end);
    }

    @Override
    public List<Allocation> findCalculatedByCreatorIdBefore(Long creatorId, Instant end) {
        return jpaRepository.findByCreatorIdAndStatusAndRecognizedAtBeforeOrderByRecognizedAtAscIdAsc(
            creatorId, AllocationStatus.CALCULATED, end);
    }

    @Override
    public List<Allocation> findAllByIds(List<UUID> ids) {
        return jpaRepository.findAllById(ids);
    }

    // saveAndFlush를 쓴다. save만 하면 INSERT가 트랜잭션 끝까지 미뤄져서 유니크 제약 위반이 이 줄에서 나지 않는다
    @Override
    public Allocation save(Allocation allocation) {
        return jpaRepository.saveAndFlush(allocation);
    }
}
