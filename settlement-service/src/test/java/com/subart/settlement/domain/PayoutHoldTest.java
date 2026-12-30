package com.subart.settlement.domain;

import com.subart.settlement.TestIds;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayoutHoldTest {

    private static final Long PAYMENT_ID = 30L;
    private static final Long CREATOR_ID = 2L;
    private static final Long ORDER_ITEM_ID = 1L;
    private static final Long REFUND_ID = 20L;
    private static final Instant REQUESTED_AT = Instant.parse("2026-12-03T04:00:00Z");     // 환불 요청이 일어난 시각
    private static final Instant REJECTED_AT = Instant.parse("2026-12-03T04:30:00Z");      // 환불 결과가 나온 시각
    private static final Instant REQUESTED_AGAIN_AT = Instant.parse("2026-12-03T04:40:00Z");
    private static final Instant RELEASED_AT = Instant.parse("2026-12-03T05:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-04T05:00:00Z");

    private final Allocation allocation = TestIds.withId(Allocation.calculate(
            ORDER_ITEM_ID, CREATOR_ID, RevenueSourceType.RENTAL_SALE, new BigDecimal("1000"),
            Instant.parse("2026-11-15T03:00:00Z"), Instant.parse("2026-11-15T03:00:01Z")));

    @Test
    @DisplayName("환불 요청으로 배분 한 건에 활성 상태의 보류를 만든다. 창작자는 배분에서 복사한다")
    void createsActiveHoldForRefund() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        assertThat(hold.getId()).isNull();      // 저장할 때 DB가 매긴다
        assertThat(hold.getPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(hold.getCreatorId()).isEqualTo(CREATOR_ID);
        assertThat(hold.getAllocationId()).isEqualTo(allocation.getId());
        assertThat(hold.getSourceKey()).isEqualTo("REFUND:" + REFUND_ID);
        assertThat(hold.getReasonCode()).isEqualTo("REFUND");
        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getReleasedAt()).isNull();
        assertThat(hold.getLastEventAt()).isEqualTo(REQUESTED_AT);
    }

    @Test
    @DisplayName("보류 요청 없이 온 환불 결과로는 처음부터 풀린 보류를 만든다")
    void createsReleasedHoldForRefund() {
        PayoutHold hold = PayoutHold.releasedForRefund(allocation, PAYMENT_ID, REFUND_ID, RELEASED_AT, REJECTED_AT);

        assertThat(hold.getPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(hold.getCreatorId()).isEqualTo(CREATOR_ID);
        assertThat(hold.getAllocationId()).isEqualTo(allocation.getId());
        assertThat(hold.getSourceKey()).isEqualTo("REFUND:" + REFUND_ID);
        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
        assertThat(hold.getLastEventAt()).isEqualTo(REJECTED_AT);
        assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);     // 배분의 상태는 바꾸지 않는다
    }

    @Test
    @DisplayName("보류를 만들어도 배분의 상태는 바뀌지 않는다")
    void doesNotChangeAllocationStatus() {
        PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        assertThat(allocation.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
    }

    @Test
    @DisplayName("배분, 결제, 환불 식별자가 비어 있으면 만들 수 없다")
    void rejectsNullArguments() {
        assertThatThrownBy(() -> PayoutHold.forRefund(null, PAYMENT_ID, REFUND_ID, REQUESTED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(allocation, null, REFUND_ID, REQUESTED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(allocation, PAYMENT_ID, null, REQUESTED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("해제하면 비활성이 되고 해제 시각을 기록한다")
    void releasesActiveHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        hold.release(RELEASED_AT, REJECTED_AT);

        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("이미 해제된 보류는 다시 해제할 수 없고 해제 시각도 그대로다")
    void rejectsReleasingTwice() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);
        hold.release(RELEASED_AT, REJECTED_AT);

        assertThatThrownBy(() -> hold.release(LATER, REQUESTED_AGAIN_AT)).isInstanceOf(IllegalStateException.class);
        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("해제 시각이 비어 있으면 해제할 수 없다")
    void rejectsNullReleaseTime() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        assertThatThrownBy(() -> hold.release(null, REJECTED_AT)).isInstanceOf(NullPointerException.class);
        assertThat(hold.isActive()).isTrue();
    }

    @Test
    @DisplayName("해제된 보류를 다시 걸면 활성이 되고 해제 시각이 지워진다")
    void reactivatesReleasedHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);
        hold.release(RELEASED_AT, REJECTED_AT);

        hold.reactivate(REQUESTED_AGAIN_AT);

        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getReleasedAt()).isNull();
    }

    @Test
    @DisplayName("보류 중인 보류는 다시 걸 수 없다")
    void rejectsReactivatingActiveHold() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        assertThatThrownBy(() -> hold.reactivate(REQUESTED_AGAIN_AT)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("해제하거나 다시 걸면 마지막으로 반영한 시각이 그 일이 일어난 시각으로 바뀐다")
    void recordsLastEventTime() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);

        hold.release(RELEASED_AT, REJECTED_AT);
        assertThat(hold.getLastEventAt()).isEqualTo(REJECTED_AT);

        hold.reactivate(REQUESTED_AGAIN_AT);
        assertThat(hold.getLastEventAt()).isEqualTo(REQUESTED_AGAIN_AT);
    }

    @Test
    @DisplayName("이미 반영한 것과 같거나 이른 시각은 지난 일이고, 늦은 시각만 새 일이다")
    void tellsStaleEvents() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);
        hold.touch(REQUESTED_AGAIN_AT);

        assertThat(hold.isStale(REJECTED_AT)).isTrue();             // 다시 요청하기 전에 나온 거절
        assertThat(hold.isStale(REQUESTED_AGAIN_AT)).isTrue();      // 같은 요청이 다시 왔다
        assertThat(hold.isStale(REQUESTED_AGAIN_AT.plusSeconds(1))).isFalse();
    }

    @Test
    @DisplayName("지난 시각으로는 해제하거나 다시 걸 수 없고 상태가 그대로다")
    void rejectsStaleTransitions() {
        PayoutHold hold = PayoutHold.forRefund(allocation, PAYMENT_ID, REFUND_ID, REQUESTED_AT);
        hold.touch(REQUESTED_AGAIN_AT);

        assertThatThrownBy(() -> hold.release(RELEASED_AT, REJECTED_AT)).isInstanceOf(IllegalStateException.class);
        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getLastEventAt()).isEqualTo(REQUESTED_AGAIN_AT);
    }
}
