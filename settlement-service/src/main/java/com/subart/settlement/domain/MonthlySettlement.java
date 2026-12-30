package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

// 월 정산서. 창작자 한 명의 한 달 치 배분을 모은 것
@Entity
@Table(
        name = "monthly_settlement",
        uniqueConstraints = @UniqueConstraint(columnNames = {"creator_id", "period_start_date"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlySettlement extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID creatorId;                 // 정산 대상. user-service creators.id

    @Column(nullable = false, updatable = false)
    private LocalDate periodStartDate;      // 정산 기간 시작일 (포함)

    @Column(nullable = false, updatable = false)
    private LocalDate periodEndDateExclusive;   // 정산 기간 종료일 (미포함)

    @Column(nullable = false)
    private LocalDate scheduledPayoutDate;  // 지급 예정일. 당월 15일

    @Column(nullable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal totalAmount;         // 지급할 금액. 제외하지 않은 정산 항목의 창작자 몫 합계

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MonthlySettlementStatus status;

    @Version
    @Column(nullable = false)
    private long version;                   // 낙관적 잠금

    // 정산 항목. DRAFT일 때만 넣을 수 있다. 한번 넣은 항목은 빼지 않는다
    @OneToMany(mappedBy = "monthlySettlement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MonthlySettlementItem> items = new ArrayList<>();

    // 정산서 생성. 항목 없이 DRAFT로 시작한다
    public static MonthlySettlement create(UUID creatorId, LocalDate periodStartDate,
                                           LocalDate periodEndDateExclusive, LocalDate scheduledPayoutDate) {
        Objects.requireNonNull(creatorId, "creatorId");
        Objects.requireNonNull(periodStartDate, "periodStartDate");
        Objects.requireNonNull(periodEndDateExclusive, "periodEndDateExclusive");
        Objects.requireNonNull(scheduledPayoutDate, "scheduledPayoutDate");
        if (!periodStartDate.isBefore(periodEndDateExclusive)) {
            throw new IllegalArgumentException(
                    "정산 기간 시작일은 종료일보다 앞서야 한다: " + periodStartDate + " ~ " + periodEndDateExclusive);
        }

        MonthlySettlement settlement = new MonthlySettlement();
        settlement.id = UuidV7.generate();
        settlement.creatorId = creatorId;
        settlement.periodStartDate = periodStartDate;
        settlement.periodEndDateExclusive = periodEndDateExclusive;
        settlement.scheduledPayoutDate = scheduledPayoutDate;
        settlement.totalAmount = Amounts.ZERO;
        settlement.status = MonthlySettlementStatus.DRAFT;
        return settlement;
    }

    // 항목은 addItem으로만 넣는다. 한번 넣은 항목은 빼지 않고, 지급하지 않을 때는 excludeItem으로 제외 표시만 한다
    public List<MonthlySettlementItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    // 배분 한 건을 편입하고 합계를 다시 계산한다. 항목 금액은 배분의 창작자 몫을 그대로 복사한다.
    // 배분의 상태는 바꾸지 않는다. 호출하는 쪽이 이어서 allocation.batch()를 부른다
    public void addItem(Allocation allocation) {
        requireDraft("항목을 넣을 수 없는 상태");
        Objects.requireNonNull(allocation, "allocation");
        if (!creatorId.equals(allocation.getCreatorId())) {
            throw new IllegalArgumentException("다른 창작자의 배분: " + allocation.getId());
        }
        if (allocation.getStatus() != AllocationStatus.CALCULATED) {
            throw new IllegalArgumentException("편입할 수 없는 배분 상태: " + allocation.getStatus());
        }
        if (items.stream().anyMatch(item -> item.getAllocationId().equals(allocation.getId()))) {
            throw new IllegalArgumentException("이미 편입된 배분: " + allocation.getId());
        }
        items.add(MonthlySettlementItem.of(this, allocation.getId(), allocation.getCreatorAmount()));
        totalAmount = sumOfItems();
    }

    // 항목 하나를 지급에서 제외하고 합계를 다시 계산한다. 항목은 정산서에 그대로 남는다.
    // 환불 요청이 들어온 배분에 쓴다. 지급을 시작하기 전(DRAFT, READY, HELD)에만 할 수 있다.
    // 배분의 상태는 바꾸지 않는다. 호출하는 쪽이 이어서 allocation.hold()를 부른다
    public void excludeItem(UUID allocationId) {
        requireBeforePayout("항목을 지급에서 제외할 수 없는 상태");
        MonthlySettlementItem item = findItem(allocationId);
        if (item.isExcluded()) {
            throw new IllegalStateException("이미 지급에서 제외한 배분: " + allocationId);
        }
        item.exclude();
        totalAmount = sumOfItems();
    }

    // 제외했던 항목을 다시 지급 대상으로 넣고 합계를 다시 계산한다. 환불이 실패했을 때 쓴다.
    // 지급을 시작하기 전(DRAFT, READY, HELD)에만 할 수 있다
    public void includeItem(UUID allocationId) {
        requireBeforePayout("항목을 다시 지급 대상으로 넣을 수 없는 상태");
        MonthlySettlementItem item = findItem(allocationId);
        if (!item.isExcluded()) {
            throw new IllegalStateException("지급에서 제외한 적 없는 배분: " + allocationId);
        }
        item.include();
        totalAmount = sumOfItems();
    }

    // 지급을 이미 시작했거나 끝냈는가. 이때는 보낸 금액을 바꿀 수 없어 항목을 제외하거나 다시 넣지 못한다
    public boolean isPayoutStarted() {
        return status == MonthlySettlementStatus.PROCESSING || status == MonthlySettlementStatus.PAID;
    }

    // 확정. 합계가 제외하지 않은 항목의 합과 같아야 한다. 이미 READY면 그대로 둔다
    public void confirm() {
        if (status == MonthlySettlementStatus.READY) {
            return;
        }
        requireDraft("확정할 수 없는 상태");
        BigDecimal sum = sumOfItems();
        if (totalAmount.compareTo(sum) != 0) {
            throw new IllegalStateException("합계가 항목의 합과 다르다: 합계 " + totalAmount + ", 항목 합 " + sum);
        }
        status = MonthlySettlementStatus.READY;
    }

    // 지급 시작. 정산금이 0원이면 지급하지 않으므로 closeWithoutPayout을 쓴다
    public void startPayout() {
        if (status != MonthlySettlementStatus.READY) {
            throw new IllegalStateException("지급을 시작할 수 없는 상태: " + status);
        }
        if (totalAmount.signum() == 0) {
            throw new IllegalStateException("정산금이 0원이면 지급을 시작할 수 없다");
        }
        status = MonthlySettlementStatus.PROCESSING;
    }

    // 정산금이 0원인 정산서는 지급 요청 없이 바로 끝낸다
    public void closeWithoutPayout() {
        if (status != MonthlySettlementStatus.READY) {
            throw new IllegalStateException("지급 없이 끝낼 수 없는 상태: " + status);
        }
        if (totalAmount.signum() != 0) {
            throw new IllegalStateException("정산금이 있으면 지급 없이 끝낼 수 없다: " + totalAmount);
        }
        status = MonthlySettlementStatus.PAID;
    }

    // 지급 완료
    public void markPaid() {
        if (status != MonthlySettlementStatus.PROCESSING) {
            throw new IllegalStateException("지급 완료로 바꿀 수 없는 상태: " + status);
        }
        status = MonthlySettlementStatus.PAID;
    }

    // 지급 보류. 확정했지만 아직 지급을 시작하지 않은 정산서만 보류할 수 있다
    public void hold() {
        if (status != MonthlySettlementStatus.READY) {
            throw new IllegalStateException("보류할 수 없는 상태: " + status);
        }
        status = MonthlySettlementStatus.HELD;
    }

    // 보류 해제. DRAFT로 돌아가 다시 확정한다
    public void release() {
        if (status != MonthlySettlementStatus.HELD) {
            throw new IllegalStateException("보류를 해제할 수 없는 상태: " + status);
        }
        status = MonthlySettlementStatus.DRAFT;
    }

    private void requireDraft(String message) {
        if (status != MonthlySettlementStatus.DRAFT) {
            throw new IllegalStateException(message + ": " + status);
        }
    }

    private void requireBeforePayout(String message) {
        if (isPayoutStarted()) {
            throw new IllegalStateException(message + ": " + status);
        }
    }

    private MonthlySettlementItem findItem(UUID allocationId) {
        Objects.requireNonNull(allocationId, "allocationId");
        return items.stream()
                .filter(item -> item.getAllocationId().equals(allocationId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("정산서에 없는 배분: " + allocationId));
    }

    // 지급에서 제외한 항목은 합계에 넣지 않는다
    private BigDecimal sumOfItems() {
        BigDecimal sum = Amounts.ZERO;
        for (MonthlySettlementItem item : items) {
            if (!item.isExcluded()) {
                sum = sum.add(item.getCreatorAmount());
            }
        }
        return sum;
    }
}
