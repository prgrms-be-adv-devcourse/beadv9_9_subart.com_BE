package com.subart.settlement.domain;

import java.util.Optional;
import java.util.UUID;

// 지급 보류 저장소. 구현은 infrastructure에 있다(PayoutHoldRepositoryAdapter)
public interface PayoutHoldRepository {

    // 배분 한 건에 같은 원천(예: REFUND:{환불 id})의 보류는 하나다
    Optional<PayoutHold> findByAllocationIdAndSourceKey(UUID allocationId, String sourceKey);

    // 저장하고 바로 DB에 보낸다. 같은 배분·같은 원천의 보류가 이미 있으면 유니크 제약에 걸린다
    PayoutHold save(PayoutHold payoutHold);
}
