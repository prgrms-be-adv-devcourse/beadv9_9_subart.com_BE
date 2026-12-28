package com.subart.settlement.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

// 금액 컬럼의 자릿수와, 밖에서 받은 금액을 그 자릿수로 맞추는 일을 한곳에 둔다. 컬럼은 numeric(19,2)
final class Amounts {

    static final int PRECISION = 19;        // 금액 전체 자릿수
    static final int SCALE = 2;             // 금액 소수 자릿수
    static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private Amounts() {
    }

    // 소수 둘째 자리로 맞춘다 (1500과 1500.00을 같은 값으로). 그보다 긴 소수는 받지 않는다
    static BigDecimal normalize(BigDecimal amount, String name) {
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException(name + "의 소수 자릿수는 " + SCALE + "자리까지다: " + amount);
        }
        return amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }
}
