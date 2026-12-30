package com.subart.content.novel.presentation.dto;

import com.subart.content.novel.application.view.NovelUnitSaleView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

// 회차의 판매 정보. order-service가 이 모양으로 받는다. 필드를 바꾸면 주문 쪽도 함께 고쳐야 한다.
@Schema(description = "회차의 판매 정보")
public record UnitSaleResponse(
    @Schema(description = "회차 식별자. 요청한 회차만, 한 번씩 나온다", example = "101") Long unitId,
    @Schema(description = "작품 주인의 식별자", example = "7") Long creatorId,
    @Schema(description = "대여 가격(원). 언제나 있다. 무료 회차는 0원이고, 팔고 있으면 0보다 크다", example = "700.00") BigDecimal price,
    @Schema(description = "대여 시간(초)", example = "259200") long durationSeconds,
    @Schema(description = "지금 팔고 있는지. 공개됐고 유료일 때만 true", example = "true") boolean onSale
) {

    public static UnitSaleResponse from(NovelUnitSaleView view) {
        return new UnitSaleResponse(view.unitId(), view.creatorId(), view.price(), view.rentalDuration().toSeconds(), view.onSale());
    }
}
