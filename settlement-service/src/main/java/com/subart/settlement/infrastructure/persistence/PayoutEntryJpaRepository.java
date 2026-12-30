package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutEntry;
import org.springframework.data.jpa.repository.JpaRepository;


interface PayoutEntryJpaRepository extends JpaRepository<PayoutEntry, Long> {
}
