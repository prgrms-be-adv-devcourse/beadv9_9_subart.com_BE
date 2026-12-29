package com.subart.order.application.order;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

// content-service의 회차 정보를 읽는 창구.
public interface UnitReader {

    // 있는 회차만 돌려준다. 없는 회차는 결과에서 빠진다.
    List<UnitSnapshot> findAll(Collection<UUID> unitIds);
}
