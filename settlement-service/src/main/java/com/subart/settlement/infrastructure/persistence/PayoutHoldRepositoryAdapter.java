package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutHold;
import com.subart.settlement.domain.PayoutHoldRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

// domain의 PayoutHoldRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다
@Repository
class PayoutHoldRepositoryAdapter implements PayoutHoldRepository {

    private final PayoutHoldJpaRepository jpaRepository;

    PayoutHoldRepositoryAdapter(PayoutHoldJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<PayoutHold> findByAllocationIdAndSourceKey(UUID allocationId, String sourceKey) {
        return jpaRepository.findByAllocationIdAndSourceKey(allocationId, sourceKey);
    }

    // saveAndFlush를 쓴다. 같은 환불로 동시에 보류를 걸면 유니크 제약 위반이 이 줄에서 난다
    @Override
    public PayoutHold save(PayoutHold payoutHold) {
        return jpaRepository.saveAndFlush(payoutHold);
    }
}
