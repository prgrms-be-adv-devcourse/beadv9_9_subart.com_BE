package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @Test
    @DisplayName("대여 가격은 100원부터 받는다")
    void acceptsFloor() {
        assertEquals(new BigDecimal("100.00"), Money.rentalPrice(new BigDecimal("100")).getAmount());
    }

    @Test
    @DisplayName("대여 가격은 1,000원까지 받는다")
    void acceptsCeiling() {
        assertEquals(new BigDecimal("1000.00"), Money.rentalPrice(new BigDecimal("1000")).getAmount());
    }

    @Test
    @DisplayName("0원이면 거절한다. 무료 회차에도 가격을 적는다")
    void rejectsZero() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.rentalPrice(BigDecimal.ZERO));
        assertEquals(NovelErrorCode.RENTAL_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("99원이면 거절한다")
    void rejectsBelowFloor() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.rentalPrice(new BigDecimal("99")));
        assertEquals(NovelErrorCode.RENTAL_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("1,001원이면 거절한다")
    void rejectsAboveCeiling() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.rentalPrice(new BigDecimal("1001")));
        assertEquals(NovelErrorCode.RENTAL_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("1원보다 작은 단위가 있으면 거절한다")
    void rejectsFraction() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.rentalPrice(new BigDecimal("100.5")));
        assertEquals(NovelErrorCode.RENTAL_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @Timeout(1)
    @DisplayName("아주 큰 수를 보내도 1초 안에 거절한다")
    void rejectsHugeNumberQuickly() {
        assertThrows(BusinessException.class, () -> Money.rentalPrice(new BigDecimal("1e10000000")));
    }

    @Test
    @DisplayName("금액이 없으면 거절한다")
    void rejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> Money.rentalPrice(null));
    }

    @Test
    @DisplayName("소수 자릿수 표기가 달라도 같은 금액이면 같은 값이다")
    void equalsIgnoresScale() {
        assertEquals(Money.rentalPrice(new BigDecimal("500")), Money.rentalPrice(new BigDecimal("500.00")));
    }
}
