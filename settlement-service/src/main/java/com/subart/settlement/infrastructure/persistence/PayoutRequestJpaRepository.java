package com.subart.settlement.infrastructure.persistence;

import com.subart.settlement.domain.PayoutRequest;
import com.subart.settlement.domain.PayoutRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

interface PayoutRequestJpaRepository extends JpaRepository<PayoutRequest, Long> {

    @Query("select r.id from PayoutRequest r where r.status = :status order by r.id")
    List<Long> findIdsByStatus(@Param("status") PayoutRequestStatus status);
}
