package com.subart.content.novel.domain;

import com.subart.common.money.Amounts;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// 소설의 금액. 지금은 회차의 대여 가격에만 쓴다. 원화만 받으므로 통화는 두지 않는다.
// 유료 회차는 100원부터 1,000원까지, 1원 단위다. 무료 회차는 0원이다. 이 규칙을 검사해 만드는 메서드는 가격을 정하는 기능에서 더한다.
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Money {

    @Column(name = "rental_price_amount", nullable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)   // numeric(19,2). 모든 서비스가 같은 자릿수를 쓴다
    private BigDecimal amount;              // 금액(원)

    // 0원보다 큰지.
    public boolean isPositive() {
        return amount.signum() > 0;
    }
}
