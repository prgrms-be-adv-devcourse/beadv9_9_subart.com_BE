package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface MonthlySettlementJpaRepository extends JpaRepository<MonthlySettlement, UUID> {

    Optional<MonthlySettlement> findByCreatorIdAndPeriodStartDate(UUID creatorId, LocalDate periodStartDate);

    @Query("select s from MonthlySettlement s join s.items i where i.allocationId = :allocationId")
    Optional<MonthlySettlement> findByItemAllocationId(@Param("allocationId") UUID allocationId);

    @Query("select s.id from MonthlySettlement s where s.periodStartDate = :periodStartDate and s.status = :status order by s.id")
    List<UUID> findIdsByPeriodStartDateAndStatus(@Param("periodStartDate") LocalDate periodStartDate,
                                                 @Param("status") MonthlySettlementStatus status);

    @Query("select s.id from MonthlySettlement s where s.status = :status and s.scheduledPayoutDate <= :date order by s.id")
    List<UUID> findIdsByStatusAndScheduledPayoutDateOnOrBefore(@Param("status") MonthlySettlementStatus status,
                                                               @Param("date") LocalDate date);
}
