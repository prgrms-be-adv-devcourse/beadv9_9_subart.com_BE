package com.subart.settlement.infrastructure;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.PayoutRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// 테스트 전용 저장소. 실제 저장소는 기능 이슈에서 필요한 것부터 만든다.
// 본문이 없어도 Spring Data가 save, saveAndFlush, findById 등을 만들어 준다.
// 다른 엔터티가 필요하면 같은 모양으로 한 줄씩 더한다
interface TestAllocationRepository extends JpaRepository<Allocation, UUID> {
}

interface TestMonthlySettlementRepository extends JpaRepository<MonthlySettlement, UUID> {
}

interface TestPayoutRequestRepository extends JpaRepository<PayoutRequest, UUID> {
}
