package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementRepository;
import com.subart.settlement.domain.MonthlySettlementStatus;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// domain의 MonthlySettlementRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다
@Repository
class MonthlySettlementRepositoryAdapter implements MonthlySettlementRepository {

    private final MonthlySettlementJpaRepository jpaRepository;

    MonthlySettlementRepositoryAdapter(MonthlySettlementJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MonthlySettlement> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<MonthlySettlement> findByCreatorIdAndPeriodStartDate(UUID creatorId, LocalDate periodStartDate) {
        return jpaRepository.findByCreatorIdAndPeriodStartDate(creatorId, periodStartDate);
    }

    @Override
    public Optional<MonthlySettlement> findByAllocationId(UUID allocationId) {
        return jpaRepository.findByItemAllocationId(allocationId);
    }

    @Override
    public List<UUID> findIdsByPeriodStartDateAndStatus(LocalDate periodStartDate, MonthlySettlementStatus status) {
        return jpaRepository.findIdsByPeriodStartDateAndStatus(periodStartDate, status);
    }

    @Override
    public List<UUID> findReadyIdsScheduledOnOrBefore(LocalDate date) {
        return jpaRepository.findIdsByStatusAndScheduledPayoutDateOnOrBefore(MonthlySettlementStatus.READY, date);
    }

    // saveAndFlush를 쓴다. 유니크 제약 위반과 버전 충돌이 이 줄에서 나게 한다
    @Override
    public MonthlySettlement save(MonthlySettlement settlement) {
        return jpaRepository.saveAndFlush(settlement);
    }
}
