package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

    private static final long MIN_TRACK_PRICE = 100;    // 트랙 가격 하한(원). 상한은 정해지지 않았다

    @Column(name = "price_amount", nullable = false)
    private long amount;                    // 금액. 범위는 만드는 쪽의 규칙이 정한다

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency;              // 통화

    public Money(long amount, Currency currency) {
        if (currency == null)
            throw new IllegalArgumentException("통화 누락");
        this.amount = amount;
        this.currency = currency;
    }

    // 트랙 소장 가격을 만든다. KRW, 100원 이상
    public static Money trackPrice(long amount) {
        if (amount < MIN_TRACK_PRICE)
            throw new IllegalArgumentException("트랙 가격 하한 미달");
        return new Money(amount, Currency.KRW);
    }
}
