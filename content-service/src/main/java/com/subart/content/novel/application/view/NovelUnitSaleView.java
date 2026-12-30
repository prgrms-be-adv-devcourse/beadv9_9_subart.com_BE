package com.subart.content.novel.application.view;

import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitWithSeason;

import java.math.BigDecimal;
import java.time.Duration;

// 회차의 판매 정보. 주문이 회차를 팔 수 있는지 확인하고 가격을 복사할 때 쓴다.
public record NovelUnitSaleView(
    Long unitId,
    Long creatorId,             // 작품의 주인
    BigDecimal price,           // 대여 가격. 팔지 않는 회차에도 있다
    Duration rentalDuration,    // 대여 시간. 끝나는 시각은 order-service가 결제한 시각에 더해 정한다
    boolean onSale              // 지금 새로 대여할 수 있는지
) {

    public static NovelUnitSaleView from(NovelUnitWithSeason found, Duration rentalDuration) {
        NovelUnit unit = found.unit();
        return new NovelUnitSaleView(
            unit.getId(),
            found.ownerCreatorId(),
            unit.getRentalPrice().getAmount(),
            rentalDuration,
            unit.isRentable(found.season())
        );
    }
}
