package com.subart.common.error;

// 메시지를 처리하다 업무 규칙에 걸렸을 때 받는 쪽이 할 일을 고르는 구분.
// 일시적 실패(DB 연결 실패 등)는 여기에 없다. BusinessException이 아닌 예외는 다시 시도한다
public enum MessageFailureKind {
    DUPLICATE,      // 이미 처리된 요청이다. 성공으로 보고 넘어간다
    RETRY,          // 먼저 와야 할 메시지가 아직 오지 않았다. 잠시 뒤 다시 시도한다
    REJECTED        // 허용되지 않는 요청이다. 다시 시도하지 않고 별도 토픽으로 보낸다
}
