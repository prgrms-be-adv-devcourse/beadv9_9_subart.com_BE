package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

    private static final int PRECISION = 19;            // 전체 자릿수. 컬럼은 numeric(19,2)
    private static final int SCALE = 2;                 // 소수 자릿수. 다른 서비스와 맞출 값
    private static final BigDecimal MIN_TRACK_PRICE = new BigDecimal("100");    // 트랙 가격 하한(원)
    private static final BigDecimal MAX_TRACK_PRICE = new BigDecimal("1000000");    // 트랙 가격 상한(원). 초기값

    @Column(name = "price_amount", nullable = false, precision = PRECISION, scale = SCALE)
    private BigDecimal amount;              // 금액

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency;              // 통화

    // 밖에서는 trackPrice로만 만든다. 그래서 Money가 있으면 이미 가격 규칙을 지킨 값이다.
    private Money(BigDecimal amount, Currency currency) {
        this.amount = amount.setScale(SCALE, RoundingMode.UNNECESSARY);     // 1500과 1500.00이 같은 값이 되도록 자릿수를 맞춘다
        this.currency = currency;
    }

    // 트랙 소장 가격을 만든다. KRW, 100원 이상 1,000,000원 이하, 1원 단위.
    // 범위를 먼저 본다. 1e10000000처럼 아주 큰 수의 자릿수를 맞추면 몇 초가 걸린다.
    public static Money trackPrice(BigDecimal amount) {
        if (amount == null)
            throw new IllegalArgumentException("금액 누락");
        boolean outOfRange = amount.compareTo(MIN_TRACK_PRICE) < 0 || amount.compareTo(MAX_TRACK_PRICE) > 0;
        if (outOfRange || amount.stripTrailingZeros().scale() > 0)      // 100.5는 소수 자릿수가 1이다
            throw new BusinessException(MusicErrorCode.TRACK_PRICE_INVALID);
        return new Money(amount, Currency.KRW);
    }
}
