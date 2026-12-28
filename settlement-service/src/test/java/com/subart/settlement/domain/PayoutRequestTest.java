package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayoutRequestTest {

    private static final UUID SETTLEMENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");
    private static final Instant NOW = Instant.parse("2026-12-15T01:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-16T02:00:00Z");
    private static final String TRANSFER_ID = "TR-0001";

    @Nested
    @DisplayName("지급 요청 생성")
    class ForSettlement {

        @Test
        @DisplayName("REQUESTED 상태로 만들고 지급 의무 키와 지급사 멱등 키를 채운다")
        void createsRequested() {
            PayoutRequest request = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), NOW);

            assertThat(request.getId()).isNotNull();
            assertThat(request.isNew()).isTrue();
            assertThat(request.getMonthlySettlementId()).isEqualTo(SETTLEMENT_ID);
            assertThat(request.getAdjustmentId()).isNull();
            assertThat(request.getObligationKey()).isEqualTo("SETTLEMENT:" + SETTLEMENT_ID);
            assertThat(request.getProviderRequestKey()).isNotBlank();
            assertThat(request.getProviderTransferId()).isNull();
            assertThat(request.getRequestedAmount()).isEqualTo(new BigDecimal("800.00"));
            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.REQUESTED);
            assertThat(request.getRequestedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("같은 정산서로 만들면 지급 의무 키는 같고 지급사 멱등 키는 다르다")
        void sameObligationKeyButDifferentProviderRequestKey() {
            PayoutRequest first = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), NOW);
            PayoutRequest second = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), NOW);

            assertThat(first.getObligationKey()).isEqualTo(second.getObligationKey());
            assertThat(first.getProviderRequestKey()).isNotEqualTo(second.getProviderRequestKey());
        }

        @ParameterizedTest(name = "요청 금액 {0}원")
        @ValueSource(strings = {"0", "0.00", "-1"})
        @DisplayName("요청 금액이 0 이하면 만들 수 없다")
        void rejectsNonPositiveAmount(String amount) {
            assertThatThrownBy(() -> PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal(amount), NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("필수 값이 비어 있으면 만들 수 없다")
        void rejectsNullArguments() {
            assertThatThrownBy(() -> PayoutRequest.forSettlement(null, new BigDecimal("800"), NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> PayoutRequest.forSettlement(SETTLEMENT_ID, null, NOW))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), null))
                    .isInstanceOf(NullPointerException.class);
        }

        @ParameterizedTest(name = "요청 금액 {0}")
        @ValueSource(strings = {"800", "800.0", "800.00", "800.000"})
        @DisplayName("자릿수 표기가 달라도 요청 금액은 소수 둘째 자리로 맞춰 담는다")
        void normalizesScale(String amount) {
            PayoutRequest request = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal(amount), NOW);

            assertThat(request.getRequestedAmount()).isEqualTo(new BigDecimal("800.00"));
        }

        @Test
        @DisplayName("요청 금액의 소수가 둘째 자리를 넘으면 만들 수 없다")
        void rejectsAmountWithTooManyDecimals() {
            assertThatThrownBy(() -> PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800.005"), NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("전송 startProcessing()")
    class StartProcessing {

        @Test
        @DisplayName("REQUESTED 지급 요청은 PROCESSING이 된다")
        void startsRequested() {
            PayoutRequest request = requestIn(PayoutRequestStatus.REQUESTED);

            request.startProcessing();

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.PROCESSING);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = PayoutRequestStatus.class, names = {"PROCESSING", "UNKNOWN", "SUCCEEDED", "FAILED"})
        @DisplayName("REQUESTED가 아니면 전송 처리할 수 없다")
        void rejectsOtherStatuses(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            assertThatThrownBy(request::startProcessing).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("이체 성공 succeed()")
    class Succeed {

        @ParameterizedTest(name = "{0} → SUCCEEDED")
        @EnumSource(value = PayoutRequestStatus.class, names = {"PROCESSING", "UNKNOWN"})
        @DisplayName("처리 중이거나 결과를 모르던 지급 요청은 성공으로 바뀌고 이체 ID를 기록한다")
        void succeedsInFlightRequest(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            request.succeed(TRANSFER_ID);

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.SUCCEEDED);
            assertThat(request.getProviderTransferId()).isEqualTo(TRANSFER_ID);
        }

        @ParameterizedTest(name = "이체 ID \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = " ")
        @DisplayName("지급사 이체 ID가 비어 있으면 성공 처리할 수 없다")
        void rejectsBlankTransferId(String transferId) {
            PayoutRequest request = requestIn(PayoutRequestStatus.PROCESSING);

            assertThatThrownBy(() -> request.succeed(transferId)).isInstanceOf(IllegalArgumentException.class);
            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.PROCESSING);
            assertThat(request.getProviderTransferId()).isNull();
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = PayoutRequestStatus.class, names = {"REQUESTED", "SUCCEEDED", "FAILED"})
        @DisplayName("보내지 않았거나 이미 결과가 정해진 지급 요청은 성공 처리할 수 없다")
        void rejectsOtherStatuses(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            assertThatThrownBy(() -> request.succeed("TR-0002")).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("이체 실패 fail()")
    class Fail {

        @ParameterizedTest(name = "{0} → FAILED")
        @EnumSource(value = PayoutRequestStatus.class, names = {"PROCESSING", "UNKNOWN"})
        @DisplayName("처리 중이거나 결과를 모르던 지급 요청은 실패로 바뀐다")
        void failsInFlightRequest(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            request.fail();

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.FAILED);
            assertThat(request.getProviderTransferId()).isNull();
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = PayoutRequestStatus.class, names = {"REQUESTED", "SUCCEEDED", "FAILED"})
        @DisplayName("보내지 않았거나 이미 결과가 정해진 지급 요청은 실패 처리할 수 없다")
        void rejectsOtherStatuses(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            assertThatThrownBy(request::fail).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("결과 모름 markUnknown()")
    class MarkUnknown {

        @Test
        @DisplayName("처리 중인 지급 요청은 결과 모름으로 바뀐다")
        void marksProcessingAsUnknown() {
            PayoutRequest request = requestIn(PayoutRequestStatus.PROCESSING);

            request.markUnknown();

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.UNKNOWN);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = PayoutRequestStatus.class, names = {"REQUESTED", "UNKNOWN", "SUCCEEDED", "FAILED"})
        @DisplayName("PROCESSING이 아니면 결과 모름으로 바꿀 수 없다")
        void rejectsOtherStatuses(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);

            assertThatThrownBy(request::markUnknown).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(from);
        }
    }

    @Nested
    @DisplayName("재처리 retry()")
    class Retry {

        @Test
        @DisplayName("실패한 지급 요청은 지급사 멱등 키를 새로 만들고 REQUESTED로 돌아간다")
        void retriesFailedRequestWithNewProviderRequestKey() {
            PayoutRequest request = requestIn(PayoutRequestStatus.FAILED);
            UUID id = request.getId();
            String obligationKey = request.getObligationKey();
            String previousKey = request.getProviderRequestKey();

            request.retry(LATER);

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.REQUESTED);
            assertThat(request.getProviderRequestKey()).isNotBlank().isNotEqualTo(previousKey);
            assertThat(request.getRequestedAt()).isEqualTo(LATER);
            assertThat(request.getId()).isEqualTo(id);
            assertThat(request.getObligationKey()).isEqualTo(obligationKey);
            assertThat(request.getRequestedAmount()).isEqualTo(new BigDecimal("800.00"));
        }

        @Test
        @DisplayName("재처리한 지급 요청은 다시 보내서 성공할 수 있다")
        void retriedRequestCanSucceed() {
            PayoutRequest request = requestIn(PayoutRequestStatus.FAILED);

            request.retry(LATER);
            request.startProcessing();
            request.succeed(TRANSFER_ID);

            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.SUCCEEDED);
            assertThat(request.getProviderTransferId()).isEqualTo(TRANSFER_ID);
        }

        @Test
        @DisplayName("결과를 모르는 지급 요청은 다시 보낼 수 없고 멱등 키도 그대로다")
        void rejectsUnknownAndKeepsProviderRequestKey() {
            PayoutRequest request = requestIn(PayoutRequestStatus.UNKNOWN);
            String previousKey = request.getProviderRequestKey();

            assertThatThrownBy(() -> request.retry(LATER)).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(PayoutRequestStatus.UNKNOWN);
            assertThat(request.getProviderRequestKey()).isEqualTo(previousKey);
            assertThat(request.getRequestedAt()).isEqualTo(NOW);
        }

        @ParameterizedTest(name = "{0}에서는 불가")
        @EnumSource(value = PayoutRequestStatus.class, names = {"REQUESTED", "PROCESSING", "SUCCEEDED"})
        @DisplayName("실패하지 않은 지급 요청은 재처리할 수 없다")
        void rejectsOtherStatuses(PayoutRequestStatus from) {
            PayoutRequest request = requestIn(from);
            String previousKey = request.getProviderRequestKey();

            assertThatThrownBy(() -> request.retry(LATER)).isInstanceOf(IllegalStateException.class);
            assertThat(request.getStatus()).isEqualTo(from);
            assertThat(request.getProviderRequestKey()).isEqualTo(previousKey);
        }
    }

    // 공개된 전이 메서드만 써서 원하는 상태의 지급 요청을 만든다
    private static PayoutRequest requestIn(PayoutRequestStatus status) {
        PayoutRequest request = PayoutRequest.forSettlement(SETTLEMENT_ID, new BigDecimal("800"), NOW);
        switch (status) {
            case REQUESTED -> { }
            case PROCESSING -> request.startProcessing();
            case UNKNOWN -> {
                request.startProcessing();
                request.markUnknown();
            }
            case SUCCEEDED -> {
                request.startProcessing();
                request.succeed(TRANSFER_ID);
            }
            case FAILED -> {
                request.startProcessing();
                request.fail();
            }
        }
        return request;
    }
}
