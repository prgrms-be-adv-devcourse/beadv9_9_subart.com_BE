package com.subart.settlement.domain;

import java.util.Optional;
import java.util.UUID;

// 배분 저장소. 구현은 infrastructure에 있다(AllocationRepositoryAdapter)
public interface AllocationRepository {

    // 주문 항목 한 건은 창작자별로 배분이 하나다. 이미 배분했는지 볼 때 쓴다
    Optional<Allocation> findByOrderItemIdAndCreatorId(UUID orderItemId, UUID creatorId);

    // 저장하고 바로 DB에 보낸다. 같은 주문 항목·창작자의 배분이 이미 있으면 유니크 제약에 걸린다
    Allocation save(Allocation allocation);
}
