package com.subart.settlement.application;

import com.subart.common.error.BusinessException;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementItem;
import com.subart.settlement.domain.MonthlySettlementRepository;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.PayoutHold;
import com.subart.settlement.domain.PayoutHoldRepository;
import com.subart.settlement.domain.SettlementErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

// 환불 요청이 들어온 주문 항목의 배분을 지급에서 멈추고(보류), 환불 결과가 나오면 푼다.
//
// 보류 중인 배분은 어느 정산서로도 지급되지 않는다.
// - 아직 정산서에 없으면(CALCULATED): HELD로 바꾼다. 월 정산은 CALCULATED만 집어 가므로 들어가지 않는다
// - DRAFT 정산서에 있으면: 정산서에서 뺀다
// - READY 정산서에 있으면: 정산서를 HELD로 바꾼다. 지급은 READY 정산서만 대상이라 지급되지 않는다
@Service
public class RefundHoldService {

    private final AllocationRepository allocationRepository;
    private final MonthlySettlementRepository settlementRepository;
    private final PayoutHoldRepository payoutHoldRepository;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public RefundHoldService(AllocationRepository allocationRepository,
                             MonthlySettlementRepository settlementRepository,
                             PayoutHoldRepository payoutHoldRepository,
                             TransactionTemplate transactionTemplate,
                             Clock clock) {
        this.allocationRepository = allocationRepository;
        this.settlementRepository = settlementRepository;
        this.payoutHoldRepository = payoutHoldRepository;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    // 환불 요청: 주문 항목의 배분마다 보류를 건다. 같은 환불로 다시 불러도 보류는 배분마다 하나다.
    // occurredAt은 환불 요청이 일어난 시각이다. 이미 반영한 것보다 늦지 않으면 반영하지 않는다
    public RefundHoldCreation hold(UUID orderItemId, UUID paymentId, UUID refundId, Instant occurredAt) {
        return retryOnceOnConflict(() -> transactionTemplate.execute(status -> holdAll(orderItemId, paymentId, refundId, occurredAt)));
    }

    // 환불 결과: 보류를 풀고 배분을 무효(환불 성공) 또는 다시 정산 대상(환불 실패)으로 바꾼다.
    // occurredAt은 환불 결과가 나온 시각이다. 이미 반영한 것보다 늦지 않으면 반영하지 않는다
    public List<RefundHoldInfo> release(UUID orderItemId, UUID refundId, RefundResult result, Instant occurredAt) {
        return retryOnceOnConflict(() -> transactionTemplate.execute(status -> releaseAll(orderItemId, refundId, result, occurredAt)));
    }

    private RefundHoldCreation holdAll(UUID orderItemId, UUID paymentId, UUID refundId, Instant occurredAt) {
        // 1. 주문 항목의 배분을 찾는다. 창작자가 여럿이면 여러 건이다
        List<Allocation> allocations = findAllocations(orderItemId);
        String sourceKey = PayoutHold.refundSourceKey(refundId);

        List<RefundHoldInfo> holds = new ArrayList<>();
        boolean created = false;
        for (Allocation allocation : allocations) {
            Optional<PayoutHold> existing = payoutHoldRepository.findByAllocationIdAndSourceKey(allocation.getId(), sourceKey);

            // 2. 이미 반영한 것보다 늦지 않은 요청이면 그대로 둔다(같은 요청이 다시 왔거나, 지난 요청이 늦게 도착했다)
            if (existing.isPresent() && existing.get().isStale(occurredAt)) {
                holds.add(RefundHoldInfo.of(existing.get(), allocation));
                continue;
            }
            // 같은 환불로 이미 보류 중이면 보류는 그대로 두고 시각만 옮긴다.
            // 거절된 뒤 다시 온 요청이 앞선 거절보다 먼저 도착한 경우다. 시각을 옮겨 두면 늦게 올 그 거절이 보류를 풀지 못한다
            if (existing.isPresent() && existing.get().isActive()) {
                existing.get().touch(occurredAt);
                payoutHoldRepository.save(existing.get());
                holds.add(RefundHoldInfo.of(existing.get(), allocation));
                continue;
            }
            // 3. 같은 환불이 이미 성공해 배분이 무효가 됐으면 그대로 둔다
            if (existing.isPresent() && allocation.getStatus() == AllocationStatus.VOID) {
                holds.add(RefundHoldInfo.of(existing.get(), allocation));
                continue;
            }

            // 4. 배분을 지급에서 멈춘다
            stopPayout(allocation);

            // 5. 보류를 남긴다. 환불이 거절된 뒤 같은 환불로 다시 온 요청이면 풀렸던 보류를 되살린다
            PayoutHold hold;
            if (existing.isPresent()) {
                hold = existing.get();
                hold.reactivate(occurredAt);
            } else {
                hold = PayoutHold.forRefund(allocation, paymentId, refundId, occurredAt);
            }
            payoutHoldRepository.save(hold);
            holds.add(RefundHoldInfo.of(hold, allocation));
            created = true;
        }
        return new RefundHoldCreation(holds, created);
    }

    // 배분을 HELD로 바꾸고, 정산서에 들어 있으면 그 정산서가 지급되지 않게 한다
    private void stopPayout(Allocation allocation) {
        switch (allocation.getStatus()) {
            // 아직 정산서에 없다
            case CALCULATED -> allocation.hold();
            // 정산서에 들어 있다. 정산서의 상태에 따라 다르다
            case BATCHED -> {
                MonthlySettlement settlement = settlementRepository.findByAllocationId(allocation.getId())
                    .orElseThrow(() -> new IllegalStateException("BATCHED 배분이 든 정산서가 없다: " + allocation.getId()));
                switch (settlement.getStatus()) {
                    case DRAFT -> settlement.removeItem(allocation.getId());    // 집계 중이면 빼고 합계를 다시 계산한다
                    case READY -> settlement.hold();                            // 확정했으면 정산서를 통째로 멈춘다
                    case HELD -> { }                                            // 다른 환불로 이미 멈춰 있다
                    // 지급사에 이미 보냈거나 지급이 끝났다. 보낸 돈의 기록은 건드리지 않는다
                    case PROCESSING, PAID -> throw new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_ALLOWED);
                }
                settlementRepository.save(settlement);
                allocation.hold();
            }
            // 다른 환불로 보류 중이거나, 지급이 끝났거나, 이미 무효다
            case HELD, SETTLED, VOID -> throw new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_ALLOWED);
        }
        allocationRepository.save(allocation);
    }

    private List<RefundHoldInfo> releaseAll(UUID orderItemId, UUID refundId, RefundResult result, Instant occurredAt) {
        // 1. 주문 항목의 배분과, 그 환불로 건 보류를 찾는다
        List<Allocation> allocations = findAllocations(orderItemId);
        String sourceKey = PayoutHold.refundSourceKey(refundId);

        List<RefundHoldInfo> holds = new ArrayList<>();
        for (Allocation allocation : allocations) {
            PayoutHold hold = payoutHoldRepository.findByAllocationIdAndSourceKey(allocation.getId(), sourceKey)
                .orElseThrow(() -> new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_FOUND));

            // 2. 이미 반영한 것보다 늦지 않은 결과면 그대로 돌려준다(같은 결과가 다시 왔거나, 지난 결과가 늦게 도착했다).
            //    거절된 뒤 다시 요청한 환불의 보류를, 늦게 도착한 앞선 거절이 풀지 못하게 한다.
            //    이미 푼 보류도 그대로 돌려준다
            if (hold.isStale(occurredAt) || !hold.isActive()) {
                holds.add(RefundHoldInfo.of(hold, allocation));
                continue;
            }

            // 3. 배분이 든 정산서가 멈춰 있으면 다시 집계 중으로 되돌리고 보류 중인 배분을 뺀다
            settlementRepository.findByAllocationId(allocation.getId()).ifPresent(this::reopen);

            // 4. 환불 성공이면 배분을 무효로, 실패면 다시 정산 대상으로 바꾼다.
            //    정산 대상으로 돌아간 배분은 다음 월 정산서 생성 때 다시 들어간다
            if (result == RefundResult.SUCCEEDED) {
                allocation.markVoid();
            } else {
                allocation.release();
            }
            allocationRepository.save(allocation);

            // 5. 보류를 푼다
            hold.release(clock.instant(), occurredAt);
            payoutHoldRepository.save(hold);
            holds.add(RefundHoldInfo.of(hold, allocation));
        }
        return holds;
    }

    // 멈춘 정산서를 DRAFT로 되돌리고, 보류 중(HELD)인 배분을 모두 뺀다.
    // 다른 환불로 아직 보류 중인 배분도 함께 뺀다. 남겨 두면 다시 확정해 지급할 때 보류 중인 배분까지 지급된다.
    // 되돌린 정산서는 다시 확정해야 지급된다
    private void reopen(MonthlySettlement settlement) {
        if (settlement.getStatus() == MonthlySettlementStatus.HELD) {
            settlement.release();
        }
        List<UUID> allocationIds = settlement.getItems().stream().map(MonthlySettlementItem::getAllocationId).toList();
        for (Allocation item : allocationRepository.findAllByIds(allocationIds)) {
            if (item.getStatus() == AllocationStatus.HELD) {
                settlement.removeItem(item.getId());
            }
        }
        settlementRepository.save(settlement);
    }

    private List<Allocation> findAllocations(UUID orderItemId) {
        List<Allocation> allocations = allocationRepository.findByOrderItemId(orderItemId);
        if (allocations.isEmpty()) {
            throw new BusinessException(SettlementErrorCode.ALLOCATION_NOT_FOUND);
        }
        return allocations;
    }

    // 같은 요청이 동시에 왔거나 월 정산·지급이 같은 배분·정산서를 동시에 바꾸면 한쪽이 유니크 제약이나 버전 충돌로 되돌려진다.
    // 그때는 처음부터 한 번 다시 한다. 다시 읽으면 먼저 끝난 쪽의 결과가 보인다
    private <T> T retryOnceOnConflict(Supplier<T> action) {
        try {
            return action.get();
        } catch (DataIntegrityViolationException | OptimisticLockingFailureException e) {
            return action.get();
        }
    }
}
