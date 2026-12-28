package com.subart.settlement.application;

import com.subart.common.error.BusinessException;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementRepository;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.SettlementErrorCode;
import com.subart.settlement.domain.SettlementPeriod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// 월 정산서를 만들고 확정한다.
// 창작자 한 명을 한 트랜잭션으로 처리한다. 한 창작자가 실패해도 다른 창작자의 정산서는 만들어진다.
// 그래서 메서드에 @Transactional을 붙이지 않고 TransactionTemplate으로 창작자마다 트랜잭션을 연다
@Service
public class MonthlySettlementService {

    private static final Logger log = LoggerFactory.getLogger(MonthlySettlementService.class);

    private final AllocationRepository allocationRepository;
    private final MonthlySettlementRepository settlementRepository;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public MonthlySettlementService(AllocationRepository allocationRepository,
                                    MonthlySettlementRepository settlementRepository,
                                    TransactionTemplate transactionTemplate,
                                    Clock clock) {
        this.allocationRepository = allocationRepository;
        this.settlementRepository = settlementRepository;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    // 그 달의 정산서를 만든다. 이번 실행에서 만들었거나 배분을 더한 정산서를 돌려준다.
    // 다시 실행해도 된다. 이미 편입된 배분은 BATCHED라서 다시 잡히지 않는다
    public List<MonthlySettlementInfo> createDrafts(YearMonth month) {
        SettlementPeriod period = SettlementPeriod.of(month);

        // 1. 끝나지 않은 달은 매출이 더 들어올 수 있어 정산하지 않는다
        if (!period.hasEnded(clock.instant())) {
            throw new BusinessException(SettlementErrorCode.SETTLEMENT_PERIOD_NOT_ENDED);
        }

        // 2. 편입할 배분이 있는 창작자를 찾는다
        List<UUID> creatorIds = allocationRepository.findCreatorIdsWithCalculatedBefore(period.endInstantExclusive());

        // 3. 창작자마다 트랜잭션을 따로 열어 정산서를 만든다
        List<MonthlySettlementInfo> result = new ArrayList<>();
        for (UUID creatorId : creatorIds) {
            try {
                MonthlySettlementInfo info = transactionTemplate.execute(status -> batchAllocations(creatorId, period));
                if (info != null) {
                    result.add(info);
                }
            } catch (DataIntegrityViolationException | OptimisticLockingFailureException e) {
                // 같은 달을 동시에 실행한 다른 요청이 이 창작자를 먼저 처리했다.
                // 이쪽 트랜잭션은 되돌려졌으므로 건너뛴다. 남은 배분이 있으면 다음 실행에서 잡힌다
                log.warn("월 정산서 생성을 건너뜀: creatorId={}, period={}, 원인={}", creatorId, month, e.getClass().getSimpleName());
            }
        }
        return result;
    }

    // 창작자 한 명의 배분을 그 달 정산서에 넣는다. 넣은 것이 없으면 null
    private MonthlySettlementInfo batchAllocations(UUID creatorId, SettlementPeriod period) {
        MonthlySettlement settlement = settlementRepository
            .findByCreatorIdAndPeriodStartDate(creatorId, period.startDate())
            .orElse(null);

        // 이미 확정했거나 지급 중인 달이면 손대지 않는다. 늦게 도착한 배분은 CALCULATED로 남아 다음 달 정산에 들어간다
        if (settlement != null && settlement.getStatus() != MonthlySettlementStatus.DRAFT) {
            return null;
        }

        // 인식 시각이 기간 끝보다 앞인 CALCULATED 배분. 시작을 따지지 않아서 앞 달에서 넘어온 배분도 함께 들어온다
        List<Allocation> allocations = allocationRepository.findCalculatedByCreatorIdBefore(
            creatorId, period.endInstantExclusive());
        if (allocations.isEmpty()) {
            return null;
        }

        if (settlement == null) {
            settlement = MonthlySettlement.create(
                creatorId, period.startDate(), period.endDateExclusive(), period.scheduledPayoutDate());
        }
        for (Allocation allocation : allocations) {
            settlement.addItem(allocation);     // 정산서에 넣고 합계를 다시 계산한다
            allocation.batch();                 // 배분은 BATCHED로. 트랜잭션이 끝날 때 함께 저장된다
        }
        return MonthlySettlementInfo.from(settlementRepository.save(settlement));
    }

    // 그 달의 DRAFT 정산서를 모두 확정한다. 이번에 확정한 정산서를 돌려준다
    public List<MonthlySettlementInfo> confirmAll(YearMonth month) {
        SettlementPeriod period = SettlementPeriod.of(month);
        List<UUID> draftIds = settlementRepository.findIdsByPeriodStartDateAndStatus(
            period.startDate(), MonthlySettlementStatus.DRAFT);

        List<MonthlySettlementInfo> result = new ArrayList<>();
        for (UUID id : draftIds) {
            try {
                result.add(confirm(id));
            } catch (OptimisticLockingFailureException e) {
                // 확정하는 사이에 다른 요청이 이 정산서를 바꿨다. 건너뛰고 다음 실행에 맡긴다
                log.warn("월 정산서 확정을 건너뜀: id={}, 원인={}", id, e.getClass().getSimpleName());
            }
        }
        return result;
    }

    // 정산서 한 건을 확정한다(DRAFT → READY). 이미 READY면 그대로 돌려준다
    public MonthlySettlementInfo confirm(UUID settlementId) {
        return transactionTemplate.execute(status -> {
            MonthlySettlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new BusinessException(SettlementErrorCode.MONTHLY_SETTLEMENT_NOT_FOUND));
            if (settlement.getStatus() != MonthlySettlementStatus.DRAFT
                && settlement.getStatus() != MonthlySettlementStatus.READY) {
                throw new BusinessException(SettlementErrorCode.MONTHLY_SETTLEMENT_NOT_CONFIRMABLE);
            }
            settlement.confirm();   // 합계가 항목의 합과 같은지 다시 확인하고 READY로 바꾼다
            return MonthlySettlementInfo.from(settlementRepository.save(settlement));
        });
    }
}
