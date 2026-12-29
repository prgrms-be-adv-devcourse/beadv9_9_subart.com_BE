package com.subart.order.infrastructure;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

// content-service의 회차 조회 API(이슈 117). 구현은 Spring이 만든다.
interface ContentUnitClient {

    // 예: GET /internal/contents/sellable?unitIds=...&unitIds=...
    // 없는 회차는 응답에서 빠진다.
    @GetExchange("/internal/contents/sellable")
    List<UnitResponse> findUnits(@RequestParam Collection<UUID> unitIds);

    record UnitResponse(UUID unitId, UUID creatorId, BigDecimal price, long durationSeconds, boolean onSale) {
    }
}
