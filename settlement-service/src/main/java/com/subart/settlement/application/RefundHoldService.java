package com.subart.settlement.application;

import com.subart.common.error.BusinessException;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementRepository;
import com.subart.settlement.domain.PayoutHold;
import com.subart.settlement.domain.PayoutHoldRepository;
import com.subart.settlement.domain.SettlementErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

// 환불 요청이 들어온 주문 항목의 배분을 지급에서 멈추고(보류), 환불 결과가 나오면 푼다.
//
// 보류 중인 배분은 지급되지 않는다.
// - 아직 정산서에 없으면(CALCULATED): HELD로 바꾼다. 월 정산은 CALCULATED만 집어 가므로 들어가지 않는다
// - 정산서에 들어 있으면(BATCHED): HELD로 바꾸고, 정산서에서는 빼지 않고 그 항목을 지급에서만 제외한다.
//   정산서의 합계가 그만큼 줄어 나머지만 지급된다. 항목이 남아 있어 왜 지급되지 않았는지 정산서에서 볼 수 있다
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

    // 환불 요청: 주문 항목의 배분에 보류를 건다. 같은 환불로 다시 불러도 보류는 하나다.
    // occurredAt은 환불 요청이 일어난 시각이다. 이미 반영한 것보다 늦지 않으면 반영하지 않는다
    public RefundHoldCreation hold(Long orderItemId, Long paymentId, Long refundId, Instant occurredAt) {
        return retryOnceOnConflict(() -> transactionTemplate.execute(status -> holdAllocation(orderItemId, paymentId, refundId, occurredAt)));
    }

    // 환불 결과: 보류를 풀고 배분을 무효(환불 성공) 또는 다시 지급 대상(환불 실패)으로 바꾼다.
    // 보류 요청 없이 온 환불 성공(예치금 환불)은 보류와 무효를 한 번에 처리한다. paymentId는 이때 남기는 보류에 쓴다.
    // occurredAt은 환불 결과가 나온 시각이다. 이미 반영한 것보다 늦지 않으면 반영하지 않는다
    public RefundHoldInfo release(Long orderItemId, Long paymentId, Long refundId, RefundResult result, Instant occurredAt) {
        return retryOnceOnConflict(() -> transactionTemplate.execute(
            status -> releaseAllocation(orderItemId, paymentId, refundId, result, occurredAt)));
    }

    private RefundHoldCreation holdAllocation(Long orderItemId, Long paymentId, Long refundId, Instant occurredAt) {
        // 1. 주문 항목의 배분을 찾는다
        Allocation allocation = findAllocation(orderItemId);
        Optional<PayoutHold> existing = payoutHoldRepository.findByAllocationIdAndSourceKey(
            allocation.getId(), PayoutHold.refundSourceKey(refundId));

        // 2. 이미 반영한 것보다 늦지 않은 요청이면 그대로 둔다(같은 요청이 다시 왔거나, 지난 요청이 늦게 도착했다)
        if (existing.isPresent() && existing.get().isStale(occurredAt)) {
            return new RefundHoldCreation(RefundHoldInfo.of(existing.get(), allocation), false);
        }
        // 같은 환불로 이미 보류 중이면 보류는 그대로 두고 시각만 옮긴다.
        // 거절된 뒤 다시 온 요청이 앞선 거절보다 먼저 도착한 경우다. 시각을 옮겨 두면 늦게 올 그 거절이 보류를 풀지 못한다
        if (existing.isPresent() && existing.get().isActive()) {
            existing.get().touch(occurredAt);
            payoutHoldRepository.save(existing.get());
            return new RefundHoldCreation(RefundHoldInfo.of(existing.get(), allocation), false);
        }
        // 3. 같은 환불이 이미 성공해 배분이 무효가 됐으면 그대로 둔다
        if (existing.isPresent() && allocation.getStatus() == AllocationStatus.VOID) {
            return new RefundHoldCreation(RefundHoldInfo.of(existing.get(), allocation), false);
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
        return new RefundHoldCreation(RefundHoldInfo.of(hold, allocation), true);
    }

    // 배분을 HELD로 바꾸고, 정산서에 들어 있으면 그 항목을 지급에서 제외한다. 정산서에서 빼지는 않는다
    private void stopPayout(Allocation allocation) {
        switch (allocation.getStatus()) {
            // 아직 정산서에 없다
            case CALCULATED -> allocation.hold();
            // 정산서에 들어 있다
            case BATCHED -> {
                MonthlySettlement settlement = settlementRepository.findByAllocationId(allocation.getId())
                    .orElseThrow(() -> new IllegalStateException("BATCHED 배분이 든 정산서가 없다: " + allocation.getId()));
                // 지급사에 이미 보냈다. 보낸 금액은 바꿀 수 없다
                if (settlement.isPayoutStarted()) {
                    throw new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_ALLOWED);
                }
                // 항목을 지급에서 제외한다. 합계가 바뀌어 정산서의 버전이 오르므로, 동시에 시작한 지급은 버전 충돌로 되돌려진다
                settlement.excludeItem(allocation.getId());
                settlementRepository.save(settlement);
                allocation.hold();
            }
            // 다른 환불로 보류 중이거나, 지급이 끝났거나, 이미 무효다
            case HELD, SETTLED, VOID -> throw new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_ALLOWED);
        }
        allocationRepository.save(allocation);
    }

    private RefundHoldInfo releaseAllocation(Long orderItemId, Long paymentId, Long refundId, RefundResult result, Instant occurredAt) {
        // 1. 주문 항목의 배분과, 그 환불로 건 보류를 찾는다
        Allocation allocation = findAllocation(orderItemId);
        Optional<PayoutHold> found = payoutHoldRepository
            .findByAllocationIdAndSourceKey(allocation.getId(), PayoutHold.refundSourceKey(refundId));

        // 2. 보류 요청 없이 결과만 온 환불이다(예치금 환불). 성공이면 보류와 무효를 한 번에 처리한다.
        //    실패면 되돌릴 보류가 없으므로 거절한다
        if (found.isEmpty()) {
            if (result != RefundResult.SUCCEEDED) {
                throw new BusinessException(SettlementErrorCode.REFUND_HOLD_NOT_FOUND);
            }
            // 배분을 지급에서 멈춘다. 지급 중이거나 지급이 끝난 배분이면 여기서 거절된다
            stopPayout(allocation);
            allocation.markVoid();
            allocationRepository.save(allocation);
            // 어느 환불로 무효가 됐는지 풀린 보류로 남긴다. 같은 결과가 다시 오면 이 보류를 찾아 그대로 돌려준다
            PayoutHold released = payoutHoldRepository.save(
                PayoutHold.releasedForRefund(allocation, paymentId, refundId, clock.instant(), occurredAt));
            return RefundHoldInfo.of(released, allocation);
        }
        PayoutHold hold = found.get();

        // 3. 이미 반영한 것보다 늦지 않은 결과면 그대로 돌려준다(같은 결과가 다시 왔거나, 지난 결과가 늦게 도착했다).
        //    거절된 뒤 다시 요청한 환불의 보류를, 늦게 도착한 앞선 거절이 풀지 못하게 한다.
        //    이미 푼 보류도 그대로 돌려준다
        if (hold.isStale(occurredAt) || !hold.isActive()) {
            return RefundHoldInfo.of(hold, allocation);
        }

        // 4. 환불 성공이면 배분을 무효로 바꾼다. 정산서에 든 항목은 지급에서 제외한 채로 남는다
        if (result == RefundResult.SUCCEEDED) {
            allocation.markVoid();
        } else {
            // 5. 환불 실패면 보류하기 전으로 되돌린다
            resumePayout(allocation);
        }
        allocationRepository.save(allocation);

        // 6. 보류를 푼다
        hold.release(clock.instant(), occurredAt);
        payoutHoldRepository.save(hold);
        return RefundHoldInfo.of(hold, allocation);
    }

    // 환불 실패: 배분을 보류하기 전 상태로 되돌린다
    private void resumePayout(Allocation allocation) {
        Optional<MonthlySettlement> found = settlementRepository.findByAllocationId(allocation.getId());

        // 정산서에 들어간 적이 없다. 다시 정산 대상이 되어 다음 월 정산서 생성 때 들어간다
        if (found.isEmpty()) {
            allocation.release();
            return;
        }
        // 이 배분을 빼고 이미 지급했다. 같은 정산서로는 다시 지급할 수 없다.
        // 다음 달 정산서에 다시 넣는 처리는 아직 없다. 보류를 그대로 두어 잘못 지급되지 않게 한다
        MonthlySettlement settlement = found.get();
        if (settlement.isPayoutStarted()) {
            throw new BusinessException(SettlementErrorCode.REFUND_FAILED_AFTER_PAYOUT);
        }
        // 제외했던 항목을 다시 지급 대상으로 넣는다. 합계가 그만큼 늘어난다
        settlement.includeItem(allocation.getId());
        settlementRepository.save(settlement);
        allocation.releaseToBatched();
    }

    // 주문 항목 하나에 창작자는 한 명이라 배분도 하나다.
    // 배분 테이블은 창작자가 다르면 여러 건을 허용하므로, 둘 이상이면 잘못 들어온 데이터로 보고 멈춘다
    private Allocation findAllocation(Long orderItemId) {
        List<Allocation> allocations = allocationRepository.findByOrderItemId(orderItemId);
        if (allocations.isEmpty()) {
            throw new BusinessException(SettlementErrorCode.ALLOCATION_NOT_FOUND);
        }
        if (allocations.size() > 1) {
            throw new IllegalStateException("주문 항목 하나에 배분이 여러 건이다: " + orderItemId);
        }
        return allocations.get(0);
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
