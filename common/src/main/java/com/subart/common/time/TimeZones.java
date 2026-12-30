package com.subart.common.time;

import java.time.ZoneId;

// 날짜와 달을 나눌 때 쓰는 시간대. 시각은 어디서나 Instant로 저장하고, 날짜가 필요할 때만 이 값으로 바꾼다.
public final class TimeZones {

    // 고객과 창작자가 보는 한국 달력. 주문번호의 날짜(order-service)와 정산 월(settlement-service)이 함께 쓴다
    public static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private TimeZones() {
    }
}
