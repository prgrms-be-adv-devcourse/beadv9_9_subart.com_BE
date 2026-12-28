package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdjustmentTest {

    private static final UUID CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID SETTLEMENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final UUID REFUND_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");
    private static final Instant NOW = Instant.parse("2026-12-15T01:00:00Z");

    @Test
    @DisplayName("지급이 끝난 배분의 창작자 몫만큼 음수 조정을 OPEN으로 만든다")
    void createsNegativeAdjustmentForSettledAllocation() {
        Allocation allocation = allocationIn(AllocationStatus.SETTLED);   // 창작자 몫 800원
        PayoutEntry payoutEntry = transferEntry();

        Adjustment adjustment = Adjustment.forRefund(allocation, payoutEntry, REFUND_ID);

        assertThat(adjustment.getId()).isNotNull();
        assertThat(adjustment.isNew()).isTrue();
        assertThat(adjustment.getAllocationId()).isEqualTo(allocation.getId());
        assertThat(adjustment.getOriginalPayoutEntryId()).isEqualTo(payoutEntry.getId());
        assertThat(adjustment.getSourceEventKey()).isEqualTo("REFUND:" + REFUND_ID);
        assertThat(adjustment.getSignedAmount()).isEqualTo(new BigDecimal("-800.00"));
        assertThat(adjustment.getReasonCode()).isEqualTo("REFUND");
        assertThat(adjustment.getStatus()).isEqualTo(AdjustmentStatus.OPEN);
    }

    @Test
    @DisplayName("배분의 상태는 바꾸지 않는다")
    void doesNotChangeAllocation() {
        Allocation allocation = allocationIn(AllocationStatus.SETTLED);

        Adjustment.forRefund(allocation, transferEntry(), REFUND_ID);

        assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.SETTLED);
    }

    @ParameterizedTest(name = "배분이 {0}이면 불가")
    @EnumSource(value = AllocationStatus.class, names = {"CALCULATED", "HELD", "BATCHED", "VOID"})
    @DisplayName("지급이 끝나지 않은 배분은 조정할 수 없다")
    void rejectsAllocationNotSettled(AllocationStatus status) {
        Allocation allocation = allocationIn(status);
        PayoutEntry payoutEntry = transferEntry();

        assertThatThrownBy(() -> Adjustment.forRefund(allocation, payoutEntry, REFUND_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("필수 값이 비어 있으면 만들 수 없다")
    void rejectsNullArguments() {
        Allocation allocation = allocationIn(AllocationStatus.SETTLED);
        PayoutEntry payoutEntry = transferEntry();

        assertThatThrownBy(() -> Adjustment.forRefund(null, payoutEntry, REFUND_ID))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Adjustment.forRefund(allocation, null, REFUND_ID))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Adjustment.forRefund(allocation, payoutEntry, null))
                .isInstanceOf(NullPointerException.class);
    }

    private static PayoutEntry transferEntry() {
        PayoutRequest request = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), NOW);
        request.startProcessing();
        request.succeed("TR-0001");
        return PayoutEntry.transfer(request, NOW);
    }

    private static Allocation allocationIn(AllocationStatus status) {
        Allocation allocation = Allocation.calculate(
                UUID.randomUUID(), CREATOR_ID, RevenueSourceType.RENTAL_SALE, new BigDecimal("1000"), NOW, NOW);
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
