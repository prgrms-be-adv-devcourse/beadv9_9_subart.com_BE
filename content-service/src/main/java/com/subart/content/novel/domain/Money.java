package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import com.subart.common.money.Amounts;
import com.subart.common.money.NovelPriceLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// 소설의 금액. 지금은 회차의 대여 가격에만 쓴다. 원화만 받으므로 통화는 두지 않는다.
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

    @Column(name = "rental_price_amount", nullable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)   // numeric(19,2). 모든 서비스가 같은 자릿수를 쓴다
    private BigDecimal amount;              // 금액(원)

    // 밖에서는 rentalPrice로만 만든다. 그래서 Money가 있으면 이미 가격 규칙을 지킨 값이다.
    private Money(BigDecimal amount) {
        this.amount = Amounts.normalize(amount, "금액");     // 500과 500.00이 같은 값이 되도록 자릿수를 맞춘다
    }

    // 회차의 대여 가격을 만든다. 100원 이상 1,000원 이하, 1원 단위. 무료 회차도 같다. 무료인지는 가격이 아니라 시즌의 무료 범위가 정한다(ND-19).
    // 범위를 먼저 본다. 1e10000000처럼 아주 큰 수의 자릿수를 맞추면 몇 초가 걸린다.
    public static Money rentalPrice(BigDecimal amount) {
        if (amount == null)
            throw new IllegalArgumentException("금액 누락");
        boolean outOfRange = amount.compareTo(BigDecimal.valueOf(NovelPriceLimits.MIN_RENTAL)) < 0
            || amount.compareTo(BigDecimal.valueOf(NovelPriceLimits.MAX_RENTAL)) > 0;
        if (outOfRange || amount.stripTrailingZeros().scale() > 0)      // 100.5는 소수 자릿수가 1이다
            throw new BusinessException(NovelErrorCode.RENTAL_PRICE_INVALID);
        return new Money(amount);
    }
}
