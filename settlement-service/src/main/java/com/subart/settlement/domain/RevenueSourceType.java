package com.subart.settlement.domain;

import lombok.Getter;

// 매출 유형. 유형마다 창작자 배분 비율이 정해져 있다
@Getter
public enum RevenueSourceType {
    RENTAL_SALE(8000);      // 회차 대여 판매. 창작자 80%. MVP는 이 값만 쓴다 (광고 매출 제외)

    private final int creatorRateBps;       // 창작자 비율. 10000bps = 100%

    RevenueSourceType(int creatorRateBps) {
        if (creatorRateBps < 0 || creatorRateBps > 10_000) {
            throw new IllegalArgumentException("창작자 비율은 0~10000bps여야 한다: " + creatorRateBps);
        }
        this.creatorRateBps = creatorRateBps;
    }
}
