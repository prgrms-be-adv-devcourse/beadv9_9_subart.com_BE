package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutHold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface PayoutHoldJpaRepository extends JpaRepository<PayoutHold, Long> {

    Optional<PayoutHold> findByAllocationIdAndSourceKey(Long allocationId, String sourceKey);
}
