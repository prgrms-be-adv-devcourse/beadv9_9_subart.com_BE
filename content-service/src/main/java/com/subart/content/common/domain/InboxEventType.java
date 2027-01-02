package com.subart.content.common.domain;

// 우리가 받아 처리하는 이벤트의 종류. 이름은 common의 EventType과 같다. 새로 처리하는 종류가 생기면 여기와 DB의 CHECK에 함께 더한다
public enum InboxEventType {
    ENTITLEMENT_GRANTED,        // 이용권이 생겼다
    ENTITLEMENT_RESTORED,       // PG가 환불을 거절해 되돌렸다
    ENTITLEMENT_REVOKED         // 이용권을 회수했다
}
