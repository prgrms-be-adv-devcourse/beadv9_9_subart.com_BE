package com.subart.settlement.application;

import java.math.BigDecimal;
import java.util.UUID;

// 지급사. 창작자에게 돈을 보내는 외부 시스템이다. 구현은 infrastructure에 있다.
// 실제 지급사가 정해지지 않아 지금은 가짜 구현(FakePayoutGateway)만 있다
public interface PayoutGateway {

    // 이체를 요청한다. 같은 멱등 키로 다시 부르면 지급사는 돈을 다시 보내지 않고 처음 결과를 돌려준다.
    // 응답을 받지 못했으면 UNKNOWN을 돌려준다. 이때는 돈이 나갔는지 알 수 없다
    PayoutResult transfer(String providerRequestKey, UUID creatorId, BigDecimal amount);

    // 앞서 보낸 이체의 결과를 멱등 키로 조회한다. 돈을 보내지 않는다
    PayoutResult inquire(String providerRequestKey);
}
