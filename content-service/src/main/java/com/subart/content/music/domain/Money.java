package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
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

    public static final long MIN_TRACK_PRICE = 100;         // 트랙 가격 하한(원). 요청 검증도 이 값을 쓴다
    public static final long MAX_TRACK_PRICE = 1_000_000;   // 트랙 가격 상한(원). 초기값

    @Column(name = "price_amount", nullable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)   // numeric(19,2). 모든 서비스가 같은 자릿수를 쓴다
    private BigDecimal amount;              // 금액

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private Currency currency;              // 통화

    // 밖에서는 trackPrice로만 만든다. 그래서 Money가 있으면 이미 가격 규칙을 지킨 값이다.
    private Money(BigDecimal amount, Currency currency) {
        this.amount = Amounts.normalize(amount, "금액");     // 1500과 1500.00이 같은 값이 되도록 자릿수를 맞춘다
        this.currency = currency;
    }

    // 트랙 소장 가격을 만든다. KRW, 100원 이상 1,000,000원 이하, 1원 단위.
    // 범위를 먼저 본다. 1e10000000처럼 아주 큰 수의 자릿수를 맞추면 몇 초가 걸린다.
    public static Money trackPrice(BigDecimal amount) {
        if (amount == null)
            throw new IllegalArgumentException("금액 누락");
        boolean outOfRange = amount.compareTo(BigDecimal.valueOf(MIN_TRACK_PRICE)) < 0
            || amount.compareTo(BigDecimal.valueOf(MAX_TRACK_PRICE)) > 0;
        if (outOfRange || amount.stripTrailingZeros().scale() > 0)      // 100.5는 소수 자릿수가 1이다
            throw new BusinessException(MusicErrorCode.TRACK_PRICE_INVALID);
        return new Money(amount, Currency.KRW);
    }
}
