package com.subart.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;

// 금액의 자릿수와, 밖에서 받은 금액을 그 자릿수로 맞추는 규칙. 모든 서비스가 같은 값을 쓴다. 컬럼은 numeric(19,2)
public final class Amounts {

    public static final int PRECISION = 19;     // 금액 전체 자릿수
    public static final int SCALE = 2;          // 금액 소수 자릿수
    public static final int INTEGER_DIGITS = PRECISION - SCALE;     // 금액 정수 자릿수(17). 요청 금액을 검증하는 @Digits에 쓴다
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(SCALE);

    private Amounts() {
    }

    // 소수 둘째 자리로 맞춘다 (1500과 1500.00을 같은 값으로). 그보다 긴 소수는 받지 않는다.
    // name은 예외 메시지에 쓰는 금액의 이름이다. 예: "기준액"
    public static BigDecimal normalize(BigDecimal amount, String name) {
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException(name + "의 소수 자릿수는 " + SCALE + "자리까지다: " + amount);
        }
        return amount.setScale(SCALE, RoundingMode.UNNECESSARY);
    }
}
