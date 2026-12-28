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

class PayoutEntryTest {

    private static final UUID SETTLEMENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final Instant REQUESTED_AT = Instant.parse("2026-12-15T01:00:00Z");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-15T01:00:03Z");

    @Test
    @DisplayName("성공한 지급 요청의 정산서·금액을 복사해 이체(TRANSFER)로 기록한다")
    void recordsTransferOfSucceededRequest() {
        PayoutRequest request = requestIn(PayoutRequestStatus.SUCCEEDED);

        PayoutEntry entry = PayoutEntry.transfer(request, OCCURRED_AT);

        assertThat(entry.getId()).isNotNull();
        assertThat(entry.isNew()).isTrue();
        assertThat(entry.getMonthlySettlementId()).isEqualTo(SETTLEMENT_ID);
        assertThat(entry.getPayoutRequestId()).isEqualTo(request.getId());
        assertThat(entry.getAdjustmentId()).isNull();
        assertThat(entry.getEntryType()).isEqualTo(PayoutEntryType.TRANSFER);
        assertThat(entry.getSignedAmount()).isEqualTo(new BigDecimal("800.00"));
        assertThat(entry.getOccurredAt()).isEqualTo(OCCURRED_AT);
    }

    @Test
    @DisplayName("지급 요청의 상태는 바꾸지 않는다")
    void doesNotChangePayoutRequest() {
        PayoutRequest request = requestIn(PayoutRequestStatus.SUCCEEDED);

        PayoutEntry.transfer(request, OCCURRED_AT);

        assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.SUCCEEDED);
    }

    @ParameterizedTest(name = "지급 요청이 {0}이면 불가")
    @EnumSource(value = PayoutRequestStatus.class, names = {"REQUESTED", "PROCESSING", "UNKNOWN", "FAILED"})
    @DisplayName("성공하지 않은 지급 요청은 원장에 기록할 수 없다")
    void rejectsRequestNotSucceeded(PayoutRequestStatus status) {
        PayoutRequest request = requestIn(status);

        assertThatThrownBy(() -> PayoutEntry.transfer(request, OCCURRED_AT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("필수 값이 비어 있으면 만들 수 없다")
    void rejectsNullArguments() {
        assertThatThrownBy(() -> PayoutEntry.transfer(null, OCCURRED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PayoutEntry.transfer(requestIn(PayoutRequestStatus.SUCCEEDED), null))
                .isInstanceOf(NullPointerException.class);
    }

    private static PayoutRequest requestIn(PayoutRequestStatus status) {
        PayoutRequest request = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), REQUESTED_AT);
        switch (status) {
            case REQUESTED -> { }
            case PROCESSING -> request.startProcessing();
            case UNKNOWN -> {
                request.startProcessing();
                request.markUnknown();
            }
            case SUCCEEDED -> {
                request.startProcessing();
                request.succeed("TR-0001");
            }
            case FAILED -> {
                request.startProcessing();
                request.fail();
            }
        }
        return request;
    }
}
