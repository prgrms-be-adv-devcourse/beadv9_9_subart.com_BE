package com.subart.settlement.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// 배분 저장소. 구현은 infrastructure에 있다(AllocationRepositoryAdapter)
public interface AllocationRepository {

    // 주문 항목 한 건은 창작자별로 배분이 하나다. 이미 배분했는지 볼 때 쓴다
    Optional<Allocation> findByOrderItemIdAndCreatorId(Long orderItemId, Long creatorId);

    // 주문 항목 한 건의 배분. 주문 항목 하나에 창작자가 한 명이라 보통 한 건이다. 환불 보류를 걸 배분을 찾을 때 쓴다
    List<Allocation> findByOrderItemId(Long orderItemId);

    // 월 정산에 넣을 배분이 있는 창작자. 인식 시각이 end보다 앞인 CALCULATED 배분을 가진 창작자다
    List<Long> findCreatorIdsWithCalculatedBefore(Instant end);

    // 창작자 한 명의 편입 대상 배분. 인식 시각이 end보다 앞인 CALCULATED 배분을 인식 시각 순으로 돌려준다
    List<Allocation> findCalculatedByCreatorIdBefore(Long creatorId, Instant end);

    // 식별자로 여러 건을 읽는다. 지급이 끝난 정산서의 배분을 SETTLED로 바꿀 때 쓴다
    List<Allocation> findAllByIds(List<UUID> ids);

    // 저장하고 바로 DB에 보낸다. 같은 주문 항목·창작자의 배분이 이미 있으면 유니크 제약에 걸린다
    Allocation save(Allocation allocation);
}
