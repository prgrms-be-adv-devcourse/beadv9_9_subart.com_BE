package com.subart.settlement.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

// 지급 요청 저장소. 구현은 infrastructure에 있다(PayoutRequestRepositoryAdapter)
public interface PayoutRequestRepository {

    Optional<PayoutRequest> findById(UUID id);

    // 주어진 상태인 지급 요청의 식별자. 재처리(FAILED)와 결과 조회(UNKNOWN) 대상을 찾을 때 쓴다
    List<UUID> findIdsByStatus(PayoutRequestStatus status);

    // 저장하고 바로 DB에 보낸다. 같은 정산서의 지급 요청이 이미 있으면 유니크 제약(obligation_key)에 걸린다
    PayoutRequest save(PayoutRequest payoutRequest);
}
