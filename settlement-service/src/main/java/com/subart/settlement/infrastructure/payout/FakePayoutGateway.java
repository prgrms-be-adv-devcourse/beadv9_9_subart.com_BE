package com.subart.settlement.infrastructure.payout;

import com.subart.settlement.application.PayoutGateway;
import com.subart.settlement.application.PayoutResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// 가짜 지급사. 실제로 돈을 보내지 않고 결과만 흉내 낸다. 실제 지급사가 정해지면 이 클래스를 바꾼다.
//
// - 멱등 키별 결과를 메모리에 기억한다. 같은 키로 다시 요청하면 처음 결과를 그대로 돌려준다(실제 지급사의 멱등 처리).
// - 서버를 다시 띄우면 기억이 사라진다.
// - 새 요청의 결과는 mode가 정한다. 기본은 성공이고, 테스트에서 setMode로 바꾼다.
@Component
public class FakePayoutGateway implements PayoutGateway {

    public enum Mode {
        SUCCEED,                    // 이체 성공
        FAIL,                       // 이체 실패
        TIMEOUT_THEN_SUCCEEDED,     // 응답이 없다. 실제로는 이체됐고, 조회하면 성공으로 나온다
        TIMEOUT_THEN_FAILED         // 응답이 없다. 실제로는 이체되지 않았고, 조회하면 실패로 나온다
    }

    // 멱등 키 → 지급사 쪽의 실제 결과
    private final Map<String, PayoutResult> results = new ConcurrentHashMap<>();

    private volatile Mode mode = Mode.SUCCEED;

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    @Override
    public PayoutResult transfer(String providerRequestKey, UUID creatorId, BigDecimal amount) {
        Mode current = mode;

        // 1. 처음 보는 키면 결과를 정해 기억한다. 이미 본 키면 기억한 결과를 그대로 쓴다
        PayoutResult actual = results.computeIfAbsent(providerRequestKey, key -> switch (current) {
            case SUCCEED, TIMEOUT_THEN_SUCCEEDED -> PayoutResult.succeeded("FAKE-" + UUID.randomUUID());
            case FAIL, TIMEOUT_THEN_FAILED -> PayoutResult.failed();
        });

        // 2. 응답 없음을 흉내 낼 때는 실제 결과를 숨기고 모른다고 답한다
        if (current == Mode.TIMEOUT_THEN_SUCCEEDED || current == Mode.TIMEOUT_THEN_FAILED) {
            return PayoutResult.unknown();
        }
        return actual;
    }

    // 받은 적 없는 키는 실패로 답한다. 요청이 지급사에 닿지 않았으니 돈도 나가지 않았다
    @Override
    public PayoutResult inquire(String providerRequestKey) {
        return results.getOrDefault(providerRequestKey, PayoutResult.failed());
    }
}
