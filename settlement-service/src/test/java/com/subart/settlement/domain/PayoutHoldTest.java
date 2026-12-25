package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayoutHoldTest {

    private static final UUID PAYMENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000030");
    private static final UUID CREATOR_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID REFUND_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");
    private static final Instant RELEASED_AT = Instant.parse("2026-12-03T05:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-04T05:00:00Z");

    @Test
    @DisplayName("환불 요청으로 활성 상태의 보류를 만든다")
    void createsActiveHoldForRefund() {
        PayoutHold hold = PayoutHold.forRefund(PAYMENT_ID, CREATOR_ID, REFUND_ID);

        assertThat(hold.getId()).isNotNull();
        assertThat(hold.isNew()).isTrue();
        assertThat(hold.getPaymentId()).isEqualTo(PAYMENT_ID);
        assertThat(hold.getCreatorId()).isEqualTo(CREATOR_ID);
        assertThat(hold.getSourceKey()).isEqualTo("REFUND:" + REFUND_ID);
        assertThat(hold.getReasonCode()).isEqualTo("REFUND");
        assertThat(hold.isActive()).isTrue();
        assertThat(hold.getReleasedAt()).isNull();
    }

    @Test
    @DisplayName("창작자를 비우면 결제 전체 보류로 만든다")
    void createsPaymentWideHoldWithoutCreator() {
        PayoutHold hold = PayoutHold.forRefund(PAYMENT_ID, null, REFUND_ID);

        assertThat(hold.getCreatorId()).isNull();
        assertThat(hold.isActive()).isTrue();
    }

    @Test
    @DisplayName("결제나 환불 식별자가 비어 있으면 만들 수 없다")
    void rejectsNullArguments() {
        assertThatThrownBy(() -> PayoutHold.forRefund(null, CREATOR_ID, REFUND_ID))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutHold.forRefund(PAYMENT_ID, CREATOR_ID, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("해제하면 비활성이 되고 해제 시각을 기록한다")
    void releasesActiveHold() {
        PayoutHold hold = PayoutHold.forRefund(PAYMENT_ID, CREATOR_ID, REFUND_ID);

        hold.release(RELEASED_AT);

        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("이미 해제된 보류는 다시 해제할 수 없고 해제 시각도 그대로다")
    void rejectsReleasingTwice() {
        PayoutHold hold = PayoutHold.forRefund(PAYMENT_ID, CREATOR_ID, REFUND_ID);
        hold.release(RELEASED_AT);

        assertThatThrownBy(() -> hold.release(LATER)).isInstanceOf(IllegalStateException.class);
        assertThat(hold.isActive()).isFalse();
        assertThat(hold.getReleasedAt()).isEqualTo(RELEASED_AT);
    }

    @Test
    @DisplayName("해제 시각이 비어 있으면 해제할 수 없다")
    void rejectsNullReleaseTime() {
        PayoutHold hold = PayoutHold.forRefund(PAYMENT_ID, CREATOR_ID, REFUND_ID);

        assertThatThrownBy(() -> hold.release(null)).isInstanceOf(NullPointerException.class);
        assertThat(hold.isActive()).isTrue();
    }
}
