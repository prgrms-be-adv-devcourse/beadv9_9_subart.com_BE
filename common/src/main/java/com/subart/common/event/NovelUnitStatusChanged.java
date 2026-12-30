package com.subart.common.event;

// 회차를 내렸거나 다시 공개했다. 시각은 EventMessage의 occurredAt이다
public record NovelUnitStatusChanged(Long unitId) {

    public NovelUnitStatusChanged {
        if (unitId == null)
            throw new IllegalArgumentException("회차는 비울 수 없음");
    }
}
