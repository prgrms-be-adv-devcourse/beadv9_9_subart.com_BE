package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface PayoutEntryJpaRepository extends JpaRepository<PayoutEntry, UUID> {
}
