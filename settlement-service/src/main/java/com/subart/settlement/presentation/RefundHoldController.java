package com.subart.settlement.presentation;

import com.subart.settlement.application.RefundHoldCreation;
import com.subart.settlement.application.RefundHoldService;
import com.subart.settlement.presentation.dto.CreateRefundHoldRequest;
import com.subart.settlement.presentation.dto.RefundHoldResponse;
import com.subart.settlement.presentation.dto.ReleaseRefundHoldRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 환불 보류. 주문·결제 도메인이 부르는 내부 API라 게이트웨이 라우트에는 없다.
// 요청을 서비스에 넘기고 결과를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다
@Tag(name = "환불 보류", description = "환불 요청이 들어온 주문 항목의 배분을 환불 결과가 나올 때까지 지급에서 멈춘다")
@RestController
@RequestMapping("/internal/settlements/refund-holds")
public class RefundHoldController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final RefundHoldService refundHoldService;

    public RefundHoldController(RefundHoldService refundHoldService) {
        this.refundHoldService = refundHoldService;
    }

    @Operation(operationId = "createRefundHold", summary = "환불 보류 요청", description = """
        환불 요청이 들어왔을 때 부른다. 주문 항목의 배분에 보류를 걸고 배분을 `HELD`로 바꾼다. 주문 항목 하나에 창작자가 한 명이라 배분과 보류도 하나다. 보류 중인 배분은 지급되지 않는다.

        - 배분이 정산서에 들어 있으면 정산서에서 빼지 않고 그 항목을 지급에서만 제외한다. 정산서의 합계가 그만큼 줄고 나머지는 그대로 지급된다.
        - 같은 `refundId`로 다시 불러도 보류는 하나다. 이미 보류 중이면 `200`으로 있는 보류를 돌려준다.
        - 환불이 거절된 뒤 같은 `refundId`로 다시 요청하면 풀렸던 보류를 다시 건다(`201`).
        - `occurredAt`이 같은 환불에서 이미 반영한 것보다 늦지 않으면 바꾸지 않고 지금 상태를 돌려준다(`200`). 늦게 도착한 지난 요청이다.""")
    @ApiResponse(responseCode = "201", description = "보류를 걸었다",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RefundHoldResponse.class)))
    @ApiResponse(responseCode = "200", description = "같은 환불로 이미 걸려 있던 보류",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RefundHoldResponse.class)))
    @ApiResponse(responseCode = "400", description = "필수 값이 없거나(`VALIDATION_FAILED`) 형식이 틀렸다(`BAD_REQUEST`)",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "404", description = "그 주문 항목의 배분이 없다. `code`는 `ALLOCATION_NOT_FOUND`. 매출 확정이 아직 도착하지 않았을 수 있다",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "409", description = "지급 중이거나 지급이 끝났거나 이미 무효가 됐거나 다른 환불로 보류 중인 배분이다. `code`는 `REFUND_HOLD_NOT_ALLOWED`",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping
    public ResponseEntity<RefundHoldResponse> create(@Valid @RequestBody CreateRefundHoldRequest request) {
        RefundHoldCreation creation = refundHoldService.hold(
            request.orderItemId(), request.paymentId(), request.refundId(), request.occurredAt());
        HttpStatus status = creation.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status)
            .body(RefundHoldResponse.of(request.orderItemId(), request.refundId(), creation.hold()));
    }

    @Operation(operationId = "releaseRefundHold", summary = "환불 결과 반영", description = """
        환불 결과가 나왔을 때 부른다. 보류를 풀고 배분의 상태를 바꾼다.

        - `SUCCEEDED`: 배분을 무효(`VOID`)로 바꾼다. 창작자에게 지급하지 않는다. 정산서에 든 항목은 지급에서 제외한 채로 남는다.
        - `FAILED`: 배분을 보류하기 전으로 되돌린다. 정산서에 들어 있었으면 `BATCHED`로 돌아가 그 정산서로 지급되고, 아니면 `CALCULATED`로 돌아가 다음 월 정산서 생성 때 들어간다.
        - 보류 요청 없이 `SUCCEEDED`만 보내도 된다(예치금 환불). 배분을 무효(`VOID`)로 바꾸고, 어느 환불이었는지 풀린 보류로 남긴다. 보류 요청 없이 온 `FAILED`는 `404`다.
        - 이미 푼 보류에 다시 부르면 바꾸지 않고 지금 상태를 돌려준다.
        - `occurredAt`이 같은 환불에서 이미 반영한 것보다 늦지 않으면 바꾸지 않고 지금 상태를 돌려준다. 거절된 뒤 다시 요청한 환불의 보류를, 늦게 도착한 앞선 거절이 풀지 않는다.""")
    @ApiResponse(responseCode = "200", description = "푼 보류와 배분의 상태",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = RefundHoldResponse.class)))
    @ApiResponse(responseCode = "400", description = "필수 값이 없거나(`VALIDATION_FAILED`) 형식이 틀렸다(`BAD_REQUEST`)",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "404", description = """
        `code`로 구분한다.
        - `ALLOCATION_NOT_FOUND`: 그 주문 항목의 배분이 없다
        - `REFUND_HOLD_NOT_FOUND`: 환불 실패(`FAILED`)인데 그 환불로 건 보류가 없다""",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "409", description = """
        `code`로 구분한다.
        - `REFUND_FAILED_AFTER_PAYOUT`: 환불 실패인데 이 배분을 빼고 이미 지급한 정산서다. 보류는 그대로 둔다
        - `REFUND_HOLD_NOT_ALLOWED`: 보류 요청 없이 온 환불 성공인데 지급 중이거나 지급이 끝났거나 다른 환불로 보류 중인 배분이다""",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping("/release")
    public RefundHoldResponse release(@Valid @RequestBody ReleaseRefundHoldRequest request) {
        return RefundHoldResponse.of(request.orderItemId(), request.refundId(),
            refundHoldService.release(request.orderItemId(), request.paymentId(), request.refundId(), request.refundResult(), request.occurredAt()));
    }
}
