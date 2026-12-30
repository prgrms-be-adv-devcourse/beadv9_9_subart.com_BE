package com.subart.order;

import java.util.concurrent.ThreadLocalRandom;

// 테스트마다 겹치지 않는 식별자. DB가 1부터 매기는 값과도 겹치지 않게 큰 수에서 고른다.
public final class TestIds {

    private TestIds() {
    }

    public static Long next() {
        return ThreadLocalRandom.current().nextLong(10_000_000_000L, 1L << 53);
    }
}
