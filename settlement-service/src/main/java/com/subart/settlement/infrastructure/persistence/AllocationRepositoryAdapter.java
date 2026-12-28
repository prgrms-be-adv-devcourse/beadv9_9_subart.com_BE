package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import org.springframework.stereotype.Repository;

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
    public Optional<Allocation> findByOrderItemIdAndCreatorId(UUID orderItemId, UUID creatorId) {
        return jpaRepository.findByOrderItemIdAndCreatorId(orderItemId, creatorId);
    }

    // saveAndFlush를 쓴다. save만 하면 INSERT가 트랜잭션 끝까지 미뤄져서 유니크 제약 위반이 이 줄에서 나지 않는다
    @Override
    public Allocation save(Allocation allocation) {
        return jpaRepository.saveAndFlush(allocation);
    }
}
