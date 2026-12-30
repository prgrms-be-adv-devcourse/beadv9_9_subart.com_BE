package com.subart.common.money;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountsTest {

    @Test
    @DisplayName("금액 자릿수는 numeric(19,2)다")
    void usesNumeric19_2() {
        assertThat(Amounts.PRECISION).isEqualTo(19);
        assertThat(Amounts.SCALE).isEqualTo(2);
        assertThat(Amounts.INTEGER_DIGITS).isEqualTo(17);
        assertThat(Amounts.ZERO).isEqualTo(new BigDecimal("0.00"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"1500", "1500.0", "1500.00", "1500.000", "1.5E+3"})
    @DisplayName("자릿수 표기가 달라도 소수 둘째 자리의 같은 값으로 맞춘다")
    void normalizesToScaleTwo(String amount) {
        assertThat(Amounts.normalize(new BigDecimal(amount), "금액")).isEqualTo(new BigDecimal("1500.00"));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"0, 0.00", "-800, -800.00", "0.5, 0.50", "-0.01, -0.01"})
    @DisplayName("0과 음수, 소수도 값을 바꾸지 않고 자릿수만 맞춘다")
    void keepsValue(String amount, String expected) {
        assertThat(Amounts.normalize(new BigDecimal(amount), "금액")).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"1000.505", "0.001", "-0.005"})
    @DisplayName("소수가 둘째 자리를 넘으면 받지 않고, 메시지에 금액의 이름을 적는다")
    void rejectsMoreThanTwoDecimals(String amount) {
        assertThatThrownBy(() -> Amounts.normalize(new BigDecimal(amount), "기준액"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("기준액");
    }
}
