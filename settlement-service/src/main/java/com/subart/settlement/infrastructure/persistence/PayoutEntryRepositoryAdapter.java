package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutEntry;
import com.subart.settlement.domain.PayoutEntryRepository;
import org.springframework.stereotype.Repository;

// domain의 PayoutEntryRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다
@Repository
class PayoutEntryRepositoryAdapter implements PayoutEntryRepository {

    private final PayoutEntryJpaRepository jpaRepository;

    PayoutEntryRepositoryAdapter(PayoutEntryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    // saveAndFlush를 쓴다. 같은 지급 요청을 원장에 두 번 적으면 유니크 제약 위반이 이 줄에서 난다
    @Override
    public PayoutEntry save(PayoutEntry payoutEntry) {
        return jpaRepository.saveAndFlush(payoutEntry);
    }
}
