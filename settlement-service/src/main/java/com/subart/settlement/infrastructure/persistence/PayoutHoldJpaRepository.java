package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutHold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface PayoutHoldJpaRepository extends JpaRepository<PayoutHold, UUID> {

    Optional<PayoutHold> findByAllocationIdAndSourceKey(UUID allocationId, String sourceKey);
}
