package com.subart.content.common.domain;

// 받은 이벤트를 어떻게 했는지. 처리하지 못한 이벤트는 저장하지 않으므로 실패는 없다
public enum InboxStatus {
    APPLIED,        // 업무 데이터에 반영했다
    IGNORED         // 이미 반영한 순번이거나 늦게 온 것이라 반영하지 않았다
}
