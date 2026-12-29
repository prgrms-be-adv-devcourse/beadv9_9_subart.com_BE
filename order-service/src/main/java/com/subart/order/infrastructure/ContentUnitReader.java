package com.subart.order.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.order.application.order.UnitReader;
import com.subart.order.application.order.UnitSnapshot;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.infrastructure.ContentUnitClient.UnitResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
class ContentUnitReader implements UnitReader {

    private final ContentUnitClient client;

    @Override
    public List<UnitSnapshot> findAll(Collection<UUID> unitIds) {
        List<UnitResponse> units;
        try {
            units = client.findUnits(unitIds);
        } catch (RestClientException | IllegalStateException e) {
            // 시간 초과, 4xx·5xx, 읽을 수 없는 응답. 켜진 content-service가 하나도 없으면 IllegalStateException이 난다.
            log.error("회차 조회 실패: {}", unitIds, e);
            throw new BusinessException(OrderErrorCode.UNIT_LOOKUP_FAILED);
        }
        checkContract(unitIds, units);
        return units.stream()
                .map(unit -> new UnitSnapshot(unit.unitId(), unit.creatorId(), unit.price(), unit.durationSeconds(), unit.onSale()))
                .toList();
    }

    // 묻지 않은 회차, 겹친 회차, 값이 빠진 판매 회차가 오면 주문을 만들지 않는다.
    private static void checkContract(Collection<UUID> requested, List<UnitResponse> units) {
        if (units == null || units.contains(null)) {
            log.error("회차 조회 응답이 비어 있음: {}", requested);
            throw new BusinessException(OrderErrorCode.UNIT_LOOKUP_FAILED);
        }
        Set<UUID> remaining = new HashSet<>(requested);
        for (UnitResponse unit : units) {
            boolean expected = remaining.remove(unit.unitId());
            boolean complete = !unit.onSale()
                    || unit.creatorId() != null && unit.price() != null && unit.price().signum() > 0 && unit.durationSeconds() > 0;
            if (!expected || !complete) {
                log.error("회차 조회 응답이 약속과 다름: {}", unit);
                throw new BusinessException(OrderErrorCode.UNIT_LOOKUP_FAILED);
            }
        }
    }
}
