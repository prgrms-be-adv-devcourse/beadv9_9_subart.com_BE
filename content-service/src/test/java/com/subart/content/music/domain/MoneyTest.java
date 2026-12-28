package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @Test
    @DisplayName("트랙 가격은 KRW로 만든다")
    void trackPriceUsesKrw() {
        Money price = Money.trackPrice(new BigDecimal("1000"));

        assertThat(price.getAmount()).isEqualByComparingTo(new BigDecimal("1000"));
        assertThat(price.getCurrency()).isEqualTo(Currency.KRW);
    }

    @Test
    @DisplayName("트랙 가격은 100원부터 받는다")
    void trackPriceAcceptsFloor() {
        assertThat(Money.trackPrice(new BigDecimal("100")).getAmount()).isEqualByComparingTo(new BigDecimal("100"));
    }

    @Test
    @DisplayName("트랙 가격은 1,000,000원까지 받는다")
    void trackPriceAcceptsCeiling() {
        assertEquals(new BigDecimal("1000000.00"), Money.trackPrice(new BigDecimal("1000000")).getAmount());
    }

    @Test
    @DisplayName("트랙 가격이 99원이면 거절한다")
    void trackPriceRejectsBelowFloor() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.trackPrice(new BigDecimal("99")));
        assertEquals(MusicErrorCode.TRACK_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("트랙 가격이 1,000,001원이면 거절한다")
    void trackPriceRejectsAboveCeiling() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.trackPrice(new BigDecimal("1000001")));
        assertEquals(MusicErrorCode.TRACK_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("트랙 가격이 음수면 거절한다")
    void trackPriceRejectsNegative() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.trackPrice(new BigDecimal("-1000")));
        assertEquals(MusicErrorCode.TRACK_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("트랙 가격에 1원보다 작은 단위가 있으면 거절한다")
    void trackPriceRejectsFraction() {
        BusinessException e = assertThrows(BusinessException.class, () -> Money.trackPrice(new BigDecimal("100.5")));
        assertEquals(MusicErrorCode.TRACK_PRICE_INVALID, e.getErrorCode());
    }

    @Test
    @Timeout(1)
    @DisplayName("아주 큰 수를 보내도 1초 안에 거절한다")
    void trackPriceRejectsHugeNumberQuickly() {
        assertThrows(BusinessException.class, () -> Money.trackPrice(new BigDecimal("1e10000000")));
    }

    @Test
    @DisplayName("트랙 가격의 금액이 없으면 거절한다")
    void trackPriceRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> Money.trackPrice(null));
    }

    @Test
    @DisplayName("금액이 같으면 같은 값이다")
    void equalsByAmount() {
        assertEquals(Money.trackPrice(new BigDecimal("500")), Money.trackPrice(new BigDecimal("500")));
    }

    @Test
    @DisplayName("소수 자릿수 표기가 달라도 같은 금액이면 같은 값이다")
    void equalsIgnoresScale() {
        assertThat(Money.trackPrice(new BigDecimal("500.00"))).isEqualTo(Money.trackPrice(new BigDecimal("500")));
    }
}
