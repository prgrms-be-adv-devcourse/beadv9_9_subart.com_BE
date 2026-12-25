package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AllocationTest {

    private static final UUID ORDER_ITEM_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Instant RECOGNIZED_AT = Instant.parse("2026-11-30T14:59:59Z");
    private static final Instant NOW = Instant.parse("2026-11-30T15:00:05Z");

    @Nested
    @DisplayName("배분 계산")
    class Calculate {

        @Test
        @DisplayName("받은 값을 그대로 담고 CALCULATED 상태로 만든다")
        void createsCalculatedAllocation() {
            Allocation allocation = Allocation.calculate(
                    ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, 1000, RECOGNIZED_AT, NOW);

            assertThat(allocation.getId()).isNotNull();
            assertThat(allocation.isNew()).isTrue();
            assertThat(allocation.getOrderItemId()).isEqualTo(ORDER_ITEM_ID);
            assertThat(allocation.getCreatorId()).isEqualTo(CREATOR_ID);
            assertThat(allocation.getRevenueSourceType()).isEqualTo(RevenueSourceType.RENTAL_SALE);
            assertThat(allocation.getBasisAmount()).isEqualTo(1000);
            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
            assertThat(allocation.getRecognizedAt()).isEqualTo(RECOGNIZED_AT);
            assertThat(allocation.getCalculatedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("창작자 비율은 매출 유형이 정한 값을 기록한다")
        void recordsRateOfRevenueSourceType() {
            Allocation allocation = calculated(1000);

            assertThat(allocation.getCreatorRateBps()).isEqualTo(8000);
        }

        @ParameterizedTest(name = "기준액 {0}원 → 창작자 {1}원, 플랫폼 {2}원")
        @CsvSource({
                "1000, 800, 200",   // 나누어떨어짐
                "100, 80, 20",      // 최저 회차 가격
                "101, 81, 20",      // 80.8 → 올림
                "103, 82, 21",      // 82.4 → 내림
                "1, 1, 0"           // 0.8 → 올림
        })
        @DisplayName("창작자 몫은 원 단위로 반올림하고 플랫폼 몫은 나머지다")
        void roundsCreatorAmountAndGivesRestToPlatform(long basisAmount, long creatorAmount, long platformAmount) {
            Allocation allocation = calculated(basisAmount);

            assertThat(allocation.getCreatorAmount()).isEqualTo(creatorAmount);
            assertThat(allocation.getPlatformAmount()).isEqualTo(platformAmount);
            assertThat(allocation.getCreatorAmount() + allocation.getPlatformAmount()).isEqualTo(basisAmount);
        }

        @ParameterizedTest(name = "기준액 {0}원")
        @ValueSource(longs = {0, -1})
        @DisplayName("기준액이 0 이하면 만들 수 없다")
        void rejectsNonPositiveBasisAmount(long basisAmount) {
            assertThatThrownBy(() -> calculated(basisAmount))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("필수 값이 비어 있으면 만들 수 없다")
        void rejectsNullArguments() {
            assertThatThrownBy(() -> Allocation.calculate(
                    null, CREATOR_ID, RevenueSourceType.RENTAL_SALE, 1000, RECOGNIZED_AT, NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> Allocation.calculate(
                    ORDER_ITEM_ID, null, RevenueSourceType.RENTAL_SALE, 1000, RECOGNIZED_AT, NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> Allocation.calculate(
                    ORDER_ITEM_ID, CREATOR_ID, null, 1000, RECOGNIZED_AT, NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> Allocation.calculate(
                    ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, 1000, null, NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> Allocation.calculate(
                    ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, 1000, RECOGNIZED_AT, null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("지급 보류 hold()")
    class Hold {

        @ParameterizedTest(name = "{0} → HELD")
        @EnumSource(value = AllocationStatus.class, names = {"CALCULATED", "BATCHED"})
        @DisplayName("지급 전 배분은 보류할 수 있다")
        void holdsUnpaidAllocation(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            allocation.hold();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.HELD);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = AllocationStatus.class, names = {"HELD", "SETTLED", "VOID"})
        @DisplayName("이미 보류됐거나 지급·무효 처리된 배분은 보류할 수 없다")
        void rejectsOtherStatuses(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            assertThatThrownBy(allocation::hold).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("보류 해제 release()")
    class Release {

        @Test
        @DisplayName("보류된 배분은 CALCULATED로 돌아간다")
        void releasesHeldAllocation() {
            Allocation allocation = allocationIn(AllocationStatus.HELD);

            allocation.release();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
        }

        @Test
        @DisplayName("정산서에 편입됐다가 보류된 배분도 CALCULATED로 돌아간다")
        void releasesAllocationHeldAfterBatch() {
            Allocation allocation = allocationIn(AllocationStatus.BATCHED);
            allocation.hold();

            allocation.release();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = AllocationStatus.class, names = {"CALCULATED", "BATCHED", "SETTLED", "VOID"})
        @DisplayName("보류 상태가 아니면 해제할 수 없다")
        void rejectsOtherStatuses(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            assertThatThrownBy(allocation::release).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("정산서 편입 batch()")
    class Batch {

        @Test
        @DisplayName("CALCULATED 배분은 정산서에 편입할 수 있다")
        void batchesCalculatedAllocation() {
            Allocation allocation = allocationIn(AllocationStatus.CALCULATED);

            allocation.batch();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.BATCHED);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = AllocationStatus.class, names = {"HELD", "BATCHED", "SETTLED", "VOID"})
        @DisplayName("CALCULATED가 아니면 편입할 수 없다")
        void rejectsOtherStatuses(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            assertThatThrownBy(allocation::batch).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("지급 완료 settle()")
    class Settle {

        @Test
        @DisplayName("정산서에 편입된 배분은 지급 완료로 바꿀 수 있다")
        void settlesBatchedAllocation() {
            Allocation allocation = allocationIn(AllocationStatus.BATCHED);

            allocation.settle();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.SETTLED);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = AllocationStatus.class, names = {"CALCULATED", "HELD", "SETTLED", "VOID"})
        @DisplayName("BATCHED가 아니면 지급 완료로 바꿀 수 없다")
        void rejectsOtherStatuses(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            assertThatThrownBy(allocation::settle).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("무효 markVoid()")
    class MarkVoid {

        @Test
        @DisplayName("보류된 배분은 무효로 바꿀 수 있다")
        void voidsHeldAllocation() {
            Allocation allocation = allocationIn(AllocationStatus.HELD);

            allocation.markVoid();

            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.VOID);
        }

        @Test
        @DisplayName("지급이 끝난 배분은 무효로 바꿀 수 없다 (음수 조정으로 되돌린다)")
        void rejectsSettledAllocation() {
            Allocation allocation = allocationIn(AllocationStatus.SETTLED);

            assertThatThrownBy(allocation::markVoid).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.SETTLED);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = AllocationStatus.class, names = {"CALCULATED", "BATCHED", "VOID"})
        @DisplayName("보류를 거치지 않은 배분은 무효로 바꿀 수 없다")
        void rejectsOtherStatuses(AllocationStatus from) {
            Allocation allocation = allocationIn(from);

            assertThatThrownBy(allocation::markVoid).isInstanceOf(IllegalStateException.class);
            assertThat(allocation.getStatus()).isEqualTo(from);
        }
    }

    private static Allocation calculated(long basisAmount) {
        return Allocation.calculate(
                ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, basisAmount, RECOGNIZED_AT, NOW);
    }

    // 공개된 전이 메서드만 써서 원하는 상태의 배분을 만든다
    private static Allocation allocationIn(AllocationStatus status) {
        Allocation allocation = calculated(1000);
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
