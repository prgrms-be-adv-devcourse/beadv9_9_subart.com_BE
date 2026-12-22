package com.subart.content.music.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    @DisplayName("트랙 가격은 KRW로 만든다")
    void trackPriceUsesKrw() {
        Money price = Money.trackPrice(1_000);

        assertThat(price.getAmount()).isEqualTo(1_000);
        assertThat(price.getCurrency()).isEqualTo(Currency.KRW);
    }

    @Test
    @DisplayName("트랙 가격은 100원부터 받는다")
    void trackPriceAcceptsFloor() {
        assertThat(Money.trackPrice(100).getAmount()).isEqualTo(100);
    }

    @ParameterizedTest
    @ValueSource(longs = {99, 0, -100})
    @DisplayName("트랙 가격이 100원 미만이면 거부한다")
    void trackPriceRejectsBelowFloor(long amount) {
        assertThatThrownBy(() -> Money.trackPrice(amount)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("금액과 통화가 같으면 같은 값이다")
    void equalsByAmountAndCurrency() {
        assertThat(new Money(500, Currency.KRW)).isEqualTo(Money.trackPrice(500));
    }

    @Test
    @DisplayName("통화가 없으면 거부한다")
    void rejectsNullCurrency() {
        assertThatThrownBy(() -> new Money(500, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
