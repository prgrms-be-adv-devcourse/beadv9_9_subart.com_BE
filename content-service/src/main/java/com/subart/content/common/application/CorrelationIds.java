package com.subart.content.common.application;

import org.slf4j.MDC;

import java.util.UUID;

// 요청 번호. 한 요청에서 생긴 변경 이력과 이벤트, 로그를 묶는다.
// 요청이 들어올 때 CorrelationIdFilter가 만들어 MDC에 넣는다. MDC는 로그 도구가 스레드마다 두는 이름표라서, 같은 요청을 처리하는 동안 어디서나 읽을 수 있다.
public final class CorrelationIds {

    public static final String MDC_KEY = "correlationId";

    private CorrelationIds() {
    }

    // 지금 요청의 번호. 요청 밖(예약 작업, 서비스를 바로 부르는 테스트)에서는 부를 때마다 새 번호다.
    public static UUID current() {
        String id = MDC.get(MDC_KEY);
        return id == null ? UUID.randomUUID() : UUID.fromString(id);
    }
}
