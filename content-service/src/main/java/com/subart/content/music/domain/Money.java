package com.subart.content.music.domain;

import com.subart.common.money.Amounts;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

    private static final BigDecimal MIN_TRACK_PRICE = new BigDecimal("100");    // 트랙 가격 하한(원). 상한은 정해지지 않았다

    @Column(name = "price_amount", nullable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)   // numeric(19,2). 모든 서비스가 같은 자릿수를 쓴다
    private BigDecimal amount;              // 금액. 범위는 만드는 쪽의 규칙이 정한다

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency;              // 통화

    public Money(BigDecimal amount, Currency currency) {
        if (amount == null)
            throw new IllegalArgumentException("금액 누락");
        if (currency == null)
            throw new IllegalArgumentException("통화 누락");
        this.amount = Amounts.normalize(amount, "금액");     // 소수 셋째 자리 이상은 거부하고, 1500과 1500.00이 같은 값이 되도록 자릿수를 맞춘다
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
