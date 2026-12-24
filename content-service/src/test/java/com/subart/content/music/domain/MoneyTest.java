package com.subart.content.music.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @ParameterizedTest
    @ValueSource(strings = {"99", "99.99", "0", "-100"})
    @DisplayName("트랙 가격이 100원 미만이면 거부한다")
    void trackPriceRejectsBelowFloor(String amount) {
        assertThatThrownBy(() -> Money.trackPrice(new BigDecimal(amount))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("금액과 통화가 같으면 같은 값이다")
    void equalsByAmountAndCurrency() {
        assertThat(new Money(new BigDecimal("500"), Currency.KRW)).isEqualTo(Money.trackPrice(new BigDecimal("500")));
    }

    @Test
    @DisplayName("소수 자릿수 표기가 달라도 같은 금액이면 같은 값이다")
    void equalsIgnoresScale() {
        assertThat(Money.trackPrice(new BigDecimal("500.00"))).isEqualTo(Money.trackPrice(new BigDecimal("500")));
    }

    @Test
    @DisplayName("소수 셋째 자리가 있으면 거부한다")
    void rejectsTooManyDecimals() {
        assertThatThrownBy(() -> new Money(new BigDecimal("500.005"), Currency.KRW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("금액이 없으면 거부한다")
    void rejectsNullAmount() {
        assertThatThrownBy(() -> new Money(null, Currency.KRW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("통화가 없으면 거부한다")
    void rejectsNullCurrency() {
        assertThatThrownBy(() -> new Money(new BigDecimal("500"), null)).isInstanceOf(IllegalArgumentException.class);
    }
}
