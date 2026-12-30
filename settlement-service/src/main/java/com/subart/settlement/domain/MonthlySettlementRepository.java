package com.subart.settlement.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// 월 정산서 저장소. 구현은 infrastructure에 있다(MonthlySettlementRepositoryAdapter)
public interface MonthlySettlementRepository {

    Optional<MonthlySettlement> findById(UUID id);

    // 창작자 한 명에 한 달 정산서는 하나다
    Optional<MonthlySettlement> findByCreatorIdAndPeriodStartDate(UUID creatorId, LocalDate periodStartDate);

    // 이 배분이 항목으로 들어 있는 정산서. 배분 하나는 정산서 하나에만 들어간다
    Optional<MonthlySettlement> findByAllocationId(UUID allocationId);

    // 그 달의 정산서 중 주어진 상태인 것의 식별자
    List<UUID> findIdsByPeriodStartDateAndStatus(LocalDate periodStartDate, MonthlySettlementStatus status);

    // 지급할 때가 된 정산서의 식별자. 확정(READY)했고 지급 예정일이 date와 같거나 앞이다
    List<UUID> findReadyIdsScheduledOnOrBefore(LocalDate date);

    // 저장하고 바로 DB에 보낸다. 항목도 함께 저장된다
    MonthlySettlement save(MonthlySettlement settlement);
}
