package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthlySettlementTest {

    private static final UUID CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID OTHER_CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final LocalDate PERIOD_START = LocalDate.of(2026, 11, 1);
    private static final LocalDate PERIOD_END_EXCLUSIVE = LocalDate.of(2026, 12, 1);
    private static final LocalDate PAYOUT_DATE = LocalDate.of(2026, 12, 15);
    private static final Instant RECOGNIZED_AT = Instant.parse("2026-11-10T03:00:00Z");
    private static final Instant NOW = Instant.parse("2026-11-10T03:00:05Z");

    @Nested
    @DisplayName("정산서 생성")
    class Create {

        @Test
        @DisplayName("항목 없이 합계 0원, DRAFT 상태로 만든다")
        void createsEmptyDraft() {
            MonthlySettlement settlement = draft();

            assertThat(settlement.getId()).isNotNull();
            assertThat(settlement.isNew()).isTrue();
            assertThat(settlement.getCreatorId()).isEqualTo(CREATOR_ID);
            assertThat(settlement.getPeriodStartDate()).isEqualTo(PERIOD_START);
            assertThat(settlement.getPeriodEndDateExclusive()).isEqualTo(PERIOD_END_EXCLUSIVE);
            assertThat(settlement.getScheduledPayoutDate()).isEqualTo(PAYOUT_DATE);
            assertThat(settlement.getTotalAmount()).isZero();
            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.DRAFT);
            assertThat(settlement.getItems()).isEmpty();
        }

        @Test
        @DisplayName("시작일이 종료일보다 앞서지 않으면 만들 수 없다")
        void rejectsInvalidPeriod() {
            assertThatThrownBy(() -> MonthlySettlement.create(CREATOR_ID, PERIOD_START, PERIOD_START, PAYOUT_DATE))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> MonthlySettlement.create(
                    CREATOR_ID, PERIOD_END_EXCLUSIVE, PERIOD_START, PAYOUT_DATE))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("필수 값이 비어 있으면 만들 수 없다")
        void rejectsNullArguments() {
            assertThatThrownBy(() -> MonthlySettlement.create(null, PERIOD_START, PERIOD_END_EXCLUSIVE, PAYOUT_DATE))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> MonthlySettlement.create(CREATOR_ID, null, PERIOD_END_EXCLUSIVE, PAYOUT_DATE))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> MonthlySettlement.create(CREATOR_ID, PERIOD_START, null, PAYOUT_DATE))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> MonthlySettlement.create(CREATOR_ID, PERIOD_START, PERIOD_END_EXCLUSIVE, null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("항목 추가 addItem()")
    class AddItem {

        @Test
        @DisplayName("배분의 식별자와 창작자 몫을 항목에 복사하고 합계에 더한다")
        void copiesAllocationAndAddsToTotal() {
            MonthlySettlement settlement = draft();
            Allocation allocation = allocation(CREATOR_ID, 1000);

            settlement.addItem(allocation);

            assertThat(settlement.getItems()).hasSize(1);
            MonthlySettlementItem item = settlement.getItems().get(0);
            assertThat(item.getId()).isNotNull();
            assertThat(item.getMonthlySettlement()).isSameAs(settlement);
            assertThat(item.getAllocationId()).isEqualTo(allocation.getId());
            assertThat(item.getCreatorAmount()).isEqualTo(new BigDecimal("800.00"));
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("800.00"));
        }

        @Test
        @DisplayName("여러 건을 넣으면 합계는 항목 창작자 몫의 합이다")
        void totalIsSumOfItems() {
            MonthlySettlement settlement = draft();

            settlement.addItem(allocation(CREATOR_ID, 1000));   // 800
            settlement.addItem(allocation(CREATOR_ID, 101));    // 81
            settlement.addItem(allocation(CREATOR_ID, 500));    // 400

            assertThat(settlement.getItems()).hasSize(3);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("1281.00"));
        }

        @Test
        @DisplayName("기준액의 자릿수 표기가 달라도 항목 금액과 합계는 소수 둘째 자리로 같고 확정된다")
        void sumsAmountsOfDifferentScale() {
            MonthlySettlement settlement = draft();

            for (String basisAmount : new String[]{"1000", "1000.0", "1000.00"}) {
                settlement.addItem(Allocation.calculate(UUID.randomUUID(), CREATOR_ID, RevenueSourceType.RENTAL_SALE,
                        new BigDecimal(basisAmount), RECOGNIZED_AT, NOW));
            }
            settlement.confirm();

            assertThat(settlement.getItems())
                    .allSatisfy(item -> assertThat(item.getCreatorAmount()).isEqualTo(new BigDecimal("800.00")));
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("2400.00"));
            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
        }

        @Test
        @DisplayName("배분의 상태는 바꾸지 않는다")
        void doesNotChangeAllocationStatus() {
            MonthlySettlement settlement = draft();
            Allocation allocation = allocation(CREATOR_ID, 1000);

            settlement.addItem(allocation);

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
        }

        @Test
        @DisplayName("다른 창작자의 배분은 넣을 수 없다")
        void rejectsAllocationOfOtherCreator() {
            MonthlySettlement settlement = draft();

            assertThatThrownBy(() -> settlement.addItem(allocation(OTHER_CREATOR_ID, 1000)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(settlement.getItems()).isEmpty();
            assertThat(settlement.getTotalAmount()).isZero();
        }

        @ParameterizedTest(name = "배분이 {0}이면 불가")
        @EnumSource(value = AllocationStatus.class, names = {"HELD", "BATCHED", "SETTLED", "VOID"})
        @DisplayName("CALCULATED가 아닌 배분은 넣을 수 없다")
        void rejectsAllocationNotCalculated(AllocationStatus allocationStatus) {
            MonthlySettlement settlement = draft();

            assertThatThrownBy(() -> settlement.addItem(allocationIn(allocationStatus)))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(settlement.getItems()).isEmpty();
        }

        @Test
        @DisplayName("같은 배분을 두 번 넣을 수 없다")
        void rejectsDuplicateAllocation() {
            MonthlySettlement settlement = draft();
            Allocation allocation = allocation(CREATOR_ID, 1000);
            settlement.addItem(allocation);

            assertThatThrownBy(() -> settlement.addItem(allocation))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(settlement.getItems()).hasSize(1);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("800.00"));
        }

        @ParameterizedTest(name = "정산서가 {0}이면 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"READY", "PROCESSING", "PAID", "HELD"})
        @DisplayName("DRAFT가 아닌 정산서에는 넣을 수 없다")
        void rejectsWhenNotDraft(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(() -> settlement.addItem(allocation(CREATOR_ID, 500)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getItems()).hasSize(1);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("800.00"));
        }
    }

    @Test
    @DisplayName("항목 목록은 밖에서 직접 고칠 수 없다")
    void itemsAreReadOnly() {
        MonthlySettlement settlement = draft();
        settlement.addItem(allocation(CREATOR_ID, 1000));

        assertThatThrownBy(() -> settlement.getItems().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(settlement.getItems()).hasSize(1);
    }

    @Nested
    @DisplayName("확정 confirm()")
    class Confirm {

        @Test
        @DisplayName("DRAFT 정산서를 READY로 확정한다")
        void confirmsDraft() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.DRAFT);

            settlement.confirm();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("800.00"));
        }

        @Test
        @DisplayName("항목이 없는 0원 정산서도 확정할 수 있다")
        void confirmsEmptyDraft() {
            MonthlySettlement settlement = draft();

            settlement.confirm();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
        }

        @Test
        @DisplayName("이미 READY면 예외 없이 그대로 둔다")
        void keepsReadyAsIs() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.READY);

            settlement.confirm();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"PROCESSING", "PAID", "HELD"})
        @DisplayName("지급 중·지급 완료·보류 상태에서는 확정할 수 없다")
        void rejectsOtherStatuses(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(settlement::confirm).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("지급 시작 startPayout()")
    class StartPayout {

        @Test
        @DisplayName("READY 정산서는 지급을 시작할 수 있다")
        void startsPayoutOfReady() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.READY);

            settlement.startPayout();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.PROCESSING);
        }

        @Test
        @DisplayName("정산금이 0원이면 지급을 시작할 수 없다")
        void rejectsZeroAmount() {
            MonthlySettlement settlement = emptyReady();

            assertThatThrownBy(settlement::startPayout).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"DRAFT", "PROCESSING", "PAID", "HELD"})
        @DisplayName("READY가 아니면 지급을 시작할 수 없다")
        void rejectsOtherStatuses(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(settlement::startPayout).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("지급 없이 종료 closeWithoutPayout()")
    class CloseWithoutPayout {

        @Test
        @DisplayName("정산금이 0원인 READY 정산서는 지급 없이 PAID로 끝낸다")
        void closesZeroAmountSettlement() {
            MonthlySettlement settlement = emptyReady();

            settlement.closeWithoutPayout();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.PAID);
        }

        @Test
        @DisplayName("정산금이 있으면 지급 없이 끝낼 수 없다")
        void rejectsNonZeroAmount() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.READY);

            assertThatThrownBy(settlement::closeWithoutPayout).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
        }

        @Test
        @DisplayName("확정하지 않은 0원 정산서는 끝낼 수 없다")
        void rejectsEmptyDraft() {
            MonthlySettlement settlement = draft();

            assertThatThrownBy(settlement::closeWithoutPayout).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.DRAFT);
        }
    }

    @Nested
    @DisplayName("지급 완료 markPaid()")
    class MarkPaid {

        @Test
        @DisplayName("지급 중인 정산서는 지급 완료로 바꿀 수 있다")
        void marksProcessingAsPaid() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.PROCESSING);

            settlement.markPaid();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.PAID);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"DRAFT", "READY", "PAID", "HELD"})
        @DisplayName("PROCESSING이 아니면 지급 완료로 바꿀 수 없다")
        void rejectsOtherStatuses(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(settlement::markPaid).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("지급 보류 hold()")
    class Hold {

        @Test
        @DisplayName("READY 정산서는 보류할 수 있다")
        void holdsReady() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.READY);

            settlement.hold();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.HELD);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"DRAFT", "PROCESSING", "PAID", "HELD"})
        @DisplayName("READY가 아니면 보류할 수 없다")
        void rejectsOtherStatuses(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(settlement::hold).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("보류 해제 release()")
    class Release {

        @Test
        @DisplayName("보류된 정산서는 DRAFT로 돌아간다")
        void releasesToDraft() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.HELD);

            settlement.release();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.DRAFT);
        }

        @Test
        @DisplayName("해제한 뒤 항목을 지급에서 제외하고 다시 확정할 수 있다")
        void canExcludeItemAndConfirmAgainAfterRelease() {
            MonthlySettlement settlement = draft();
            Allocation refunded = allocation(CREATOR_ID, 1000);   // 800
            Allocation kept = allocation(CREATOR_ID, 500);        // 400
            settlement.addItem(refunded);
            settlement.addItem(kept);
            settlement.confirm();
            settlement.hold();

            settlement.release();
            settlement.excludeItem(refunded.getId());
            settlement.confirm();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("400.00"));
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"DRAFT", "READY", "PROCESSING", "PAID"})
        @DisplayName("보류 상태가 아니면 해제할 수 없다")
        void rejectsOtherStatuses(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);

            assertThatThrownBy(settlement::release).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("항목을 지급에서 제외 excludeItem(), 다시 넣기 includeItem()")
    class ExcludeItem {

        @Test
        @DisplayName("제외하면 항목은 남고 합계에서만 빠진다")
        void excludesItemFromTotal() {
            MonthlySettlement settlement = draft();
            Allocation refunded = allocation(CREATOR_ID, 1000);   // 800
            Allocation kept = allocation(CREATOR_ID, 500);        // 400
            settlement.addItem(refunded);
            settlement.addItem(kept);

            settlement.excludeItem(refunded.getId());

            assertThat(settlement.getItems()).hasSize(2);
            assertThat(settlement.getItems())
                    .filteredOn(MonthlySettlementItem::isExcluded)
                    .extracting(MonthlySettlementItem::getAllocationId)
                    .containsExactly(refunded.getId());
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("400.00"));
        }

        @Test
        @DisplayName("확정한(READY) 정산서에서도 제외할 수 있고 상태는 그대로다")
        void excludesItemOfReadySettlement() {
            MonthlySettlement settlement = draft();
            Allocation refunded = allocation(CREATOR_ID, 1000);   // 800
            Allocation kept = allocation(CREATOR_ID, 500);        // 400
            settlement.addItem(refunded);
            settlement.addItem(kept);
            settlement.confirm();

            settlement.excludeItem(refunded.getId());

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("400.00"));
        }

        @Test
        @DisplayName("제외한 항목이 있어도 확정할 수 있다. 합계는 제외하지 않은 항목의 합이다")
        void confirmsWithExcludedItem() {
            MonthlySettlement settlement = draft();
            Allocation refunded = allocation(CREATOR_ID, 1000);
            Allocation kept = allocation(CREATOR_ID, 500);
            settlement.addItem(refunded);
            settlement.addItem(kept);
            settlement.excludeItem(refunded.getId());

            settlement.confirm();

            assertThat(settlement.getStatus()).isEqualTo(MonthlySettlementStatus.READY);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("400.00"));
        }

        @Test
        @DisplayName("다시 넣으면 합계에 돌아온다")
        void includesItemAgain() {
            MonthlySettlement settlement = draft();
            Allocation refunded = allocation(CREATOR_ID, 1000);   // 800
            Allocation kept = allocation(CREATOR_ID, 500);        // 400
            settlement.addItem(refunded);
            settlement.addItem(kept);
            settlement.excludeItem(refunded.getId());

            settlement.includeItem(refunded.getId());

            assertThat(settlement.getItems()).noneMatch(MonthlySettlementItem::isExcluded);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("1200.00"));
        }

        @Test
        @DisplayName("이미 제외한 항목을 또 제외하거나, 제외한 적 없는 항목을 다시 넣을 수 없다")
        void rejectsRepeating() {
            MonthlySettlement settlement = draft();
            Allocation allocation = allocation(CREATOR_ID, 1000);
            settlement.addItem(allocation);

            assertThatThrownBy(() -> settlement.includeItem(allocation.getId())).isInstanceOf(IllegalStateException.class);
            settlement.excludeItem(allocation.getId());
            assertThatThrownBy(() -> settlement.excludeItem(allocation.getId())).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("0.00"));
        }

        @Test
        @DisplayName("정산서에 없는 배분은 제외할 수 없다")
        void rejectsUnknownAllocation() {
            MonthlySettlement settlement = settlementIn(MonthlySettlementStatus.DRAFT);

            assertThatThrownBy(() -> settlement.excludeItem(UUID.randomUUID())).isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = MonthlySettlementStatus.class, names = {"PROCESSING", "PAID"})
        @DisplayName("지급을 시작했거나 끝낸 정산서에서는 제외할 수 없고 합계가 그대로다")
        void rejectsAfterPayoutStarted(MonthlySettlementStatus from) {
            MonthlySettlement settlement = settlementIn(from);
            UUID allocationId = settlement.getItems().get(0).getAllocationId();

            assertThat(settlement.isPayoutStarted()).isTrue();
            assertThatThrownBy(() -> settlement.excludeItem(allocationId)).isInstanceOf(IllegalStateException.class);
            assertThat(settlement.getTotalAmount()).isEqualTo(new BigDecimal("800.00"));
        }
    }

    private static MonthlySettlement draft() {
        return MonthlySettlement.create(CREATOR_ID, PERIOD_START, PERIOD_END_EXCLUSIVE, PAYOUT_DATE);
    }

    // 항목 없이 확정한 0원 정산서
    private static MonthlySettlement emptyReady() {
        MonthlySettlement settlement = draft();
        settlement.confirm();
        return settlement;
    }

    // 창작자 몫 800원짜리 항목 하나를 가진 정산서를, 공개된 전이 메서드만 써서 원하는 상태로 만든다
    private static MonthlySettlement settlementIn(MonthlySettlementStatus status) {
        MonthlySettlement settlement = draft();
        settlement.addItem(allocation(CREATOR_ID, 1000));
        switch (status) {
            case DRAFT -> { }
            case READY -> settlement.confirm();
            case PROCESSING -> {
                settlement.confirm();
                settlement.startPayout();
            }
            case PAID -> {
                settlement.confirm();
                settlement.startPayout();
                settlement.markPaid();
            }
            case HELD -> {
                settlement.confirm();
                settlement.hold();
            }
        }
        return settlement;
    }

    private static Allocation allocation(UUID creatorId, long basisAmount) {
        return Allocation.calculate(
                UUID.randomUUID(), creatorId, RevenueSourceType.RENTAL_SALE, BigDecimal.valueOf(basisAmount), RECOGNIZED_AT, NOW);
    }

    private static Allocation allocationIn(AllocationStatus status) {
        Allocation allocation = allocation(CREATOR_ID, 1000);
        switch (status) {
            case CALCULATED -> { }
            case HELD -> allocation.hold();
            case BATCHED -> allocation.batch();
            case SETTLED -> {
                allocation.batch();
                allocation.settle();
            }
            case VOID -> {
                allocation.hold();
                allocation.markVoid();
            }
        }
        return allocation;
    }
}
