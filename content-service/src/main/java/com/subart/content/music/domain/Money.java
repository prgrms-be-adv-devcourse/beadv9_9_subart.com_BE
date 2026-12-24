package com.subart.content.music.domain;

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
    private static final BigDecimal MIN_TRACK_PRICE = new BigDecimal("100");    // 트랙 가격 하한(원). 상한은 정해지지 않았다

    @Column(name = "price_amount", nullable = false, precision = PRECISION, scale = SCALE)
    private BigDecimal amount;              // 금액. 범위는 만드는 쪽의 규칙이 정한다

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency;              // 통화

    public Money(BigDecimal amount, Currency currency) {
        if (amount == null)
            throw new IllegalArgumentException("금액 누락");
        if (currency == null)
            throw new IllegalArgumentException("통화 누락");
        if (amount.stripTrailingZeros().scale() > SCALE)
            throw new IllegalArgumentException("금액 소수 자릿수 초과");
        this.amount = amount.setScale(SCALE, RoundingMode.UNNECESSARY);     // 1500과 1500.00이 같은 값이 되도록 자릿수를 맞춘다
        this.currency = currency;
    }

    // 트랙 소장 가격을 만든다. KRW, 100원 이상
    public static Money trackPrice(BigDecimal amount) {
        Money price = new Money(amount, Currency.KRW);
        if (price.amount.compareTo(MIN_TRACK_PRICE) < 0)
            throw new IllegalArgumentException("트랙 가격 하한 미달");
        return price;
    }
}
