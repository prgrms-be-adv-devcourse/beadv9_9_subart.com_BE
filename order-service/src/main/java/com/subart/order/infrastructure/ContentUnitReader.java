package com.subart.order.infrastructure;

import com.subart.order.application.order.UnitReader;
import com.subart.order.application.order.UnitSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

// 임시 구현. 어떤 회차든 700원에 72시간 대여로 팔고 있다고 답한다. 값은 정해진 것이 아니다(Q10).
// content-service에 회차 조회 API가 아직 없다. API가 생기면 그것을 부르는 어댑터로 바꾼다. 쓰는 쪽은 바뀌지 않는다.
@Component
class ContentUnitReader implements UnitReader {

    private static final UUID CREATOR_ID = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final BigDecimal PRICE = new BigDecimal("700");
    private static final Duration RENTAL_DURATION = Duration.ofHours(72);

    @Override
    public List<UnitSnapshot> findAll(Collection<UUID> unitIds) {
        return unitIds.stream()
                .map(unitId -> new UnitSnapshot(unitId, CREATOR_ID, PRICE, RENTAL_DURATION.toSeconds(), true))
                .toList();
    }
}
