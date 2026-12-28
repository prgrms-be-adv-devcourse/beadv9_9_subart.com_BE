package com.subart.settlement.presentation;

import com.subart.settlement.application.AllocationCommandService;
import com.subart.settlement.application.AllocationCreation;
import com.subart.settlement.presentation.dto.AllocationResponse;
import com.subart.settlement.presentation.dto.CreateAllocationRequest;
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

// 배분 생성. 다른 서비스(주문·결제)가 부르는 내부 API라 게이트웨이 라우트에는 없다.
// 요청을 Command로 바꿔 서비스에 넘기고 결과를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다
@Tag(name = "배분", description = "확정된 매출을 창작자 몫과 플랫폼 몫으로 나눈다")
@RestController
@RequestMapping("/internal/settlements/allocations")
public class AllocationController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final AllocationCommandService allocationCommandService;

    public AllocationController(AllocationCommandService allocationCommandService) {
        this.allocationCommandService = allocationCommandService;
    }

    @Operation(operationId = "createAllocation", summary = "배분 생성", description = """
        확정된 매출 한 건(주문 항목 하나, 창작자 한 명)을 창작자 몫과 플랫폼 몫으로 나눠 저장한다.

        - 배분 비율은 보내지 않는다. 매출 유형이 정한다(`RENTAL_SALE`은 창작자 80%).
        - 창작자 몫은 기준액 × 비율을 원 단위로 반올림하고, 플랫폼 몫은 기준액에서 창작자 몫을 뺀 나머지다.
        - 같은 요청을 다시 보내도 된다. 주문 항목과 창작자가 같은 배분이 이미 있고 기준액, 매출 유형, 결제 승인 시각(`approvedAt`)이 같으면
          새로 만들지 않고 그 배분을 `200`으로 돌려준다. 응답을 받지 못했을 때는 같은 본문으로 다시 보내면 된다.
        - `approvedAt`은 마이크로초까지 저장한다. 그보다 잘게 보낸 값은 버린다. 응답에서는 `recognizedAt`(매출 인식 시각)으로 나온다.""")
    @ApiResponse(responseCode = "201", description = "배분을 새로 만들었다",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = AllocationResponse.class)))
    @ApiResponse(responseCode = "200", description = "같은 요청으로 이미 만든 배분이 있어 그것을 돌려준다. 새로 만들지 않았다",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = AllocationResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 필수 값이 없다, 기준액이 0 이하다, 기준액이 소수 셋째 자리 이상이거나 정수부가 17자리를 넘는다. 어떤 항목인지 `errors`에 있다
        - `BAD_REQUEST`: 본문이 JSON이 아니다, 식별자가 UUID 형식이 아니다, 없는 매출 유형이다, 시각 형식이 틀렸다""",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "409", description = """
        같은 주문 항목·창작자의 배분이 이미 있는데 기준액, 매출 유형, 결제 승인 시각 중 하나가 다르다. `code`는 `ALLOCATION_CONFLICT`. \
        이미 만든 배분은 바뀌지 않는다""",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping
    public ResponseEntity<AllocationResponse> create(@Valid @RequestBody CreateAllocationRequest request) {
        AllocationCreation result = allocationCommandService.create(request.toCommand());
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(AllocationResponse.from(result.allocation()));
    }
}
