package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.RefundHoldInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

// 주문 항목 한 건에 걸린 환불 보류. 배분(창작자)마다 하나다
@Schema(description = "주문 항목 한 건의 환불 보류")
public record RefundHoldListResponse(
    @Schema(description = "주문 항목") UUID orderItemId,
    @Schema(description = "환불 식별자") UUID refundId,
    @Schema(description = "보류 수. 주문 항목의 배분 수와 같다", example = "1") int count,
    @Schema(description = "배분마다 하나씩인 보류") List<RefundHoldResponse> holds
) {

    public static RefundHoldListResponse of(UUID orderItemId, UUID refundId, List<RefundHoldInfo> infos) {
        return new RefundHoldListResponse(orderItemId, refundId, infos.size(),
            infos.stream().map(RefundHoldResponse::from).toList());
    }
}
