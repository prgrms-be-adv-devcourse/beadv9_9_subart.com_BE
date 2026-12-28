package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutRequest;
import com.subart.settlement.domain.PayoutRequestRepository;
import com.subart.settlement.domain.PayoutRequestStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

// domain의 PayoutRequestRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다
@Repository
class PayoutRequestRepositoryAdapter implements PayoutRequestRepository {

    private final PayoutRequestJpaRepository jpaRepository;

    PayoutRequestRepositoryAdapter(PayoutRequestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<PayoutRequest> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<UUID> findIdsByStatus(PayoutRequestStatus status) {
        return jpaRepository.findIdsByStatus(status);
    }

    // saveAndFlush를 쓴다. 유니크 제약 위반과 버전 충돌이 이 줄에서 나게 한다
    @Override
    public PayoutRequest save(PayoutRequest payoutRequest) {
        return jpaRepository.saveAndFlush(payoutRequest);
    }
}
