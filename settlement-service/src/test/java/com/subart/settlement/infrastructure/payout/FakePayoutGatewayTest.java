package com.subart.settlement.infrastructure.payout;

import com.subart.settlement.TestIds;
import com.subart.settlement.application.PayoutResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class FakePayoutGatewayTest {

    private static final BigDecimal AMOUNT = new BigDecimal("800.00");

    private final FakePayoutGateway gateway = new FakePayoutGateway();
    private final Long creatorId = TestIds.random();

    @Test
    @DisplayName("같은 멱등 키로 다시 요청하면 모드가 바뀌어도 처음 결과를 그대로 돌려준다")
    void returnsSameResultForSameKey() {
        PayoutResult first = gateway.transfer("key-1", creatorId, AMOUNT);
        gateway.setMode(FakePayoutGateway.Mode.FAIL);
        PayoutResult second = gateway.transfer("key-1", creatorId, AMOUNT);

        assertThat(first.status()).isEqualTo(PayoutResult.Status.SUCCEEDED);
        assertThat(second).isEqualTo(first);
    }

    @Test
    @DisplayName("응답 없음 모드는 UNKNOWN을 돌려주고, 조회하면 실제 결과가 나온다")
    void hidesActualResultOnTimeout() {
        gateway.setMode(FakePayoutGateway.Mode.TIMEOUT_THEN_SUCCEEDED);
        assertThat(gateway.transfer("key-1", creatorId, AMOUNT).status()).isEqualTo(PayoutResult.Status.UNKNOWN);
        assertThat(gateway.inquire("key-1").status()).isEqualTo(PayoutResult.Status.SUCCEEDED);
        assertThat(gateway.inquire("key-1").providerTransferId()).isNotBlank();

        gateway.setMode(FakePayoutGateway.Mode.TIMEOUT_THEN_FAILED);
        assertThat(gateway.transfer("key-2", creatorId, AMOUNT).status()).isEqualTo(PayoutResult.Status.UNKNOWN);
        assertThat(gateway.inquire("key-2").status()).isEqualTo(PayoutResult.Status.FAILED);
    }

    @Test
    @DisplayName("받은 적 없는 키를 조회하면 실패로 답한다")
    void inquiresUnknownKeyAsFailed() {
        assertThat(gateway.inquire("never-sent").status()).isEqualTo(PayoutResult.Status.FAILED);
    }
}
