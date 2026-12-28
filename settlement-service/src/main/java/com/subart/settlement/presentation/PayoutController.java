package com.subart.settlement.presentation;

import com.subart.settlement.application.PayoutService;
import com.subart.settlement.presentation.dto.PayoutListResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 정산서 지급, 재처리, 결과 조회. 운영 작업용 내부 API라 게이트웨이 라우트에는 없다.
// 요청을 서비스에 넘기고 결과를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다
@Tag(name = "지급", description = "확정한 정산서를 창작자에게 지급한다. 지금은 가짜 지급사에 연결되어 있어 실제 돈은 나가지 않는다")
@RestController
@RequestMapping("/internal/settlements/payouts")
public class PayoutController {

    private final PayoutService payoutService;

    public PayoutController(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @Operation(operationId = "payDueSettlements", summary = "지급 실행", description = """
        지급 예정일(한국 날짜)이 된 `READY` 정산서를 지급한다. 요청 본문은 없다.

        - 정산서를 `PROCESSING`으로 바꾸고 지급 요청을 만든 뒤 지급사에 보낸다.
        - 이체가 성공하면 지급 원장에 기록하고 정산서를 `PAID`, 배분을 `SETTLED`로 바꾼다.
        - 이체가 실패하면 지급 요청이 `FAILED`로 남는다. 재처리 API로 다시 보낸다.
        - 응답을 받지 못하면 지급 요청이 `UNKNOWN`으로 남는다. 다시 보내지 않고 결과 조회 API로 확인한다.
        - 정산금이 0원이면 지급 요청 없이 바로 `PAID`가 된다.
        - 다시 실행해도 된다. 한 정산서에 지급 요청은 하나이고, 한 번 시작한 정산서는 다시 지급하지 않는다.""")
    @ApiResponse(responseCode = "200", description = "이번 실행이 처리한 지급. 대상이 없으면 빈 목록",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = PayoutListResponse.class)))
    @PostMapping
    public PayoutListResponse payDue() {
        return PayoutListResponse.of(payoutService.payDue());
    }

    @Operation(operationId = "retryFailedPayouts", summary = "실패한 지급 재처리", description = """
        `FAILED` 지급 요청을 지급사 멱등 키를 새로 만들어 다시 보낸다. 요청 본문은 없다.
        결과를 모르는(`UNKNOWN`) 지급 요청은 이미 이체됐을 수 있어 다시 보내지 않는다.""")
    @ApiResponse(responseCode = "200", description = "이번 실행이 다시 보낸 지급. 대상이 없으면 빈 목록",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = PayoutListResponse.class)))
    @PostMapping("/retry")
    public PayoutListResponse retryFailed() {
        return PayoutListResponse.of(payoutService.retryFailed());
    }

    @Operation(operationId = "inquireUnknownPayouts", summary = "결과를 모르는 지급 조회", description = """
        `UNKNOWN` 지급 요청의 결과를 보낼 때 쓴 멱등 키로 지급사에 조회해 반영한다. 돈을 다시 보내지 않는다. 요청 본문은 없다.
        이체됐으면 `SUCCEEDED`(정산서 `PAID`), 이체되지 않았으면 `FAILED`가 되고, 여전히 모르면 `UNKNOWN`으로 남는다.""")
    @ApiResponse(responseCode = "200", description = "이번 실행이 조회한 지급. 대상이 없으면 빈 목록",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = PayoutListResponse.class)))
    @PostMapping("/inquire")
    public PayoutListResponse inquireUnknown() {
        return PayoutListResponse.of(payoutService.inquireUnknown());
    }
}
