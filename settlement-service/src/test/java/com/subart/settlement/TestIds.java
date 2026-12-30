package com.subart.settlement;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.ThreadLocalRandom;

// 테스트에서 쓰는 식별자를 만든다.
// random(): 다른 서비스가 매기는 식별자(창작자, 주문 항목, 결제, 환불)를 흉내 낸다.
//           테스트끼리 같은 DB를 쓰므로 겹치지 않게 큰 범위에서 무작위로 뽑는다
// withId(): DB 없이 도는 도메인 테스트에서 이미 저장된 객체를 흉내 낸다
public final class TestIds {

    private TestIds() {
    }

    public static Long random() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }

    // 엔터티의 id는 저장할 때 DB가 매겨서 저장 전에는 null이다. 저장된 것처럼 id를 채워 돌려준다
    public static <T> T withId(T entity) {
        ReflectionTestUtils.setField(entity, "id", random());
        return entity;
    }
}
