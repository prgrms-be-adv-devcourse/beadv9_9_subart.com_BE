package com.subart.settlement;

import java.util.concurrent.ThreadLocalRandom;

// 테스트에서 다른 서비스가 매기는 식별자(창작자, 주문 항목, 결제, 환불)를 흉내 낸다.
// 테스트끼리 같은 DB를 쓰므로 겹치지 않게 큰 범위에서 무작위로 뽑는다
public final class TestIds {

    private TestIds() {
    }

    public static Long random() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }
}
