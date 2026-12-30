package com.subart.settlement.domain;

import com.subart.common.error.MessageFailureKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

// 메시지를 처리하다 난 오류를 다시 시도할지 가르는 구분을 본다. 수신 코드가 이 값으로 할 일을 고른다
class SettlementErrorCodeTest {

    @Test
    @DisplayName("먼저 올 요청을 기다리면 되는 오류는 RETRY다")
    void retryCodes() {
        // 환불 이벤트가 결제 확정보다 먼저 왔다
        assertThat(SettlementErrorCode.ALLOCATION_NOT_FOUND.messageFailureKind()).isEqualTo(MessageFailureKind.RETRY);
        // 환불 거절이 환불 요청보다 먼저 왔다
        assertThat(SettlementErrorCode.REFUND_HOLD_NOT_FOUND.messageFailureKind()).isEqualTo(MessageFailureKind.RETRY);
    }

    // 오류 코드를 새로 더하면 여기에 자동으로 들어온다. RETRY나 DUPLICATE로 정했으면 names에 더한다
    @ParameterizedTest
    @EnumSource(value = SettlementErrorCode.class, mode = EnumSource.Mode.EXCLUDE,
        names = {"ALLOCATION_NOT_FOUND", "REFUND_HOLD_NOT_FOUND"})
    @DisplayName("나머지 오류는 다시 시도하지 않는 REJECTED다")
    void otherCodesAreRejected(SettlementErrorCode code) {
        assertThat(code.messageFailureKind()).isEqualTo(MessageFailureKind.REJECTED);
    }
}
