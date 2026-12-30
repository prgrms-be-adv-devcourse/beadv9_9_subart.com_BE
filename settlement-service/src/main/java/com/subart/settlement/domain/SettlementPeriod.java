package com.subart.settlement.domain;

import com.subart.common.time.TimeZones;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;

// 정산 기간 한 달. 한국 시각으로 그 달 1일 00:00부터 다음 달 1일 00:00 전까지다.
// 창작자와 운영자가 보는 달력과 맞추려고 한국 시각으로 자른다
public record SettlementPeriod(YearMonth month) {

    public static final ZoneId ZONE = TimeZones.KOREA;
    private static final int PAYOUT_DAY = 15;       // 전월 수입을 당월 15일에 지급한다 (POL-17)

    public SettlementPeriod {
        Objects.requireNonNull(month, "month");
    }

    public static SettlementPeriod of(YearMonth month) {
        return new SettlementPeriod(month);
    }

    // 기간 시작일 (포함)
    public LocalDate startDate() {
        return month.atDay(1);
    }

    // 기간 종료일 (미포함). 다음 달 1일
    public LocalDate endDateExclusive() {
        return month.plusMonths(1).atDay(1);
    }

    // 기간이 끝나는 순간 (미포함). 매출 인식 시각이 이보다 앞이면 이 달까지의 매출이다
    public Instant endInstantExclusive() {
        return endDateExclusive().atStartOfDay(ZONE).toInstant();
    }

    // 지급 예정일. 다음 달 15일. 휴일이어도 미루지 않는다(휴일 기준이 아직 없다)
    public LocalDate scheduledPayoutDate() {
        return month.plusMonths(1).atDay(PAYOUT_DAY);
    }

    // 기간이 끝났는지. 끝나지 않은 달은 매출이 더 들어올 수 있어 정산하지 않는다
    public boolean hasEnded(Instant now) {
        return !now.isBefore(endInstantExclusive());
    }
}
