package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayoutHoldTest {

    private static final UUID PAYMENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000030");
    private static final UUID CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID ORDER_ITEM_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID REFUND_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");
    private static final Instant RELEASED_AT = Instant.parse("2026-12-03T05:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-04T05:00:00Z");

    private final Allocation allocation = Allocation.calculate(
            ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, new BigDecimal("1000"),
            Instant.parse("2026-11-15T03:00:00Z"), Instant.parse("2026-11-15T03:00:01Z"));

    @Test
    @DisplayName("환불 요청으로 배분 한 건에 활성 상태의 보류를 만든다. 창작자는 배분에서 복사한다")
    void createsActiveHoldForRefund() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);

        assertThat(hold.getId()).isNotNull();
        assertThat(hold.isNew()).isTrue();
        assertThat(hold.getPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(hold.getCreatorId()).isEqualTo(CREATOR_ID);
        assertThat(hold.getAllocationId()).isEqualTo(allocation.getId());
        assertThat(hold.getSourceKey()).isEqualTo("REFUND:" + REFUND_ID);
        assertThat(hold.getReasonCode()).isEqualTo("REFUND");
        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getReleasedAt()).isNull();
    }

    @Test
    @DisplayName("보류를 만들어도 배분의 상태는 바뀌지 않는다")
    void doesNotChangeAllocationStatus() {
        PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);

        assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
    }

    @Test
    @DisplayName("배분, 결제, 환불 식별자가 비어 있으면 만들 수 없다")
    void rejectsNullArguments() {
        assertThatThrownBy(() -> PayoutHold.forRefund(null, PAYMENT_ID, REFUND_ID))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(allocation, null, REFUND_ID))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(allocation, PAYMENT_ID, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("해제하면 비활성이 되고 해제 시각을 기록한다")
    void releasesActiveHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);

        hold.release(RELEASED_AT);

        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("이미 해제된 보류는 다시 해제할 수 없고 해제 시각도 그대로다")
    void rejectsReleasingTwice() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);
        hold.release(RELEASED_AT);

        assertThatThrownBy(() -> hold.release(LATER)).isInstanceOf(IllegalStateException.class);
        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("해제 시각이 비어 있으면 해제할 수 없다")
    void rejectsNullReleaseTime() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);

        assertThatThrownBy(() -> hold.release(null)).isInstanceOf(NullPointerException.class);
        assertThat(hold.isActive()).isTrue();
    }

    @Test
    @DisplayName("해제된 보류를 다시 걸면 활성이 되고 해제 시각이 지워진다")
    void reactivatesReleasedHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);
        hold.release(RELEASED_AT);

        hold.reactivate();

        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getReleasedAt()).isNull();
    }

    @Test
    @DisplayName("보류 중인 보류는 다시 걸 수 없다")
    void rejectsReactivatingActiveHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID);

        assertThatThrownBy(hold::reactivate).isInstanceOf(IllegalStateException.class);
    }
}
