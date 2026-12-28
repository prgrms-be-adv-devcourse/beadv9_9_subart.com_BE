package com.subart.settlement.presentation.dto;

import com.subart.settlement.application.PayoutInfo;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 한 번의 실행이 처리한 지급 목록
@Schema(description = "이번 실행이 처리한 지급")
public record PayoutListResponse(
    @Schema(description = "이번 실행이 처리한 정산서 수", example = "1") int count,
    @Schema(description = "이번 실행이 처리한 지급. 손대지 않은 정산서는 들어 있지 않다") List<PayoutResponse> payouts
) {

    public static PayoutListResponse of(List<PayoutInfo> infos) {
        return new PayoutListResponse(infos.size(), infos.stream().map(PayoutResponse::from).toList());
    }
}
