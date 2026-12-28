package com.subart.settlement.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementPeriodTest {

    private final SettlementPeriod november = SettlementPeriod.of(YearMonth.of(2026, 11));

    @Test
    @DisplayName("기간은 그 달 1일부터 다음 달 1일 전까지이고 지급 예정일은 다음 달 15일이다")
    void datesOfPeriod() {
        assertThat(november.startDate()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(november.endDateExclusive()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(november.scheduledPayoutDate()).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    @DisplayName("12월 정산의 종료일과 지급 예정일은 다음 해로 넘어간다")
    void decemberRollsOverToNextYear() {
        SettlementPeriod december = SettlementPeriod.of(YearMonth.of(2026, 12));

        assertThat(december.endDateExclusive()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(december.scheduledPayoutDate()).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    @DisplayName("기간의 끝은 한국 시각 다음 달 1일 00:00이다 (UTC로는 전날 15:00)")
    void endInstantIsMidnightInSeoul() {
        assertThat(november.endInstantExclusive()).isEqualTo(Instant.parse("2026-11-30T15:00:00Z"));
    }

    @Test
    @DisplayName("한국 시각 다음 달 1일 00:00이 되어야 끝난 달이다")
    void hasEndedAtMidnightInSeoul() {
        assertThat(november.hasEnded(Instant.parse("2026-11-30T14:59:59.999999Z"))).isFalse();
        assertThat(november.hasEnded(Instant.parse("2026-11-30T15:00:00Z"))).isTrue();
    }
}
