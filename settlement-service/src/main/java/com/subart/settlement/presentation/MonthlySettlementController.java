package com.subart.settlement.presentation;

import com.subart.settlement.application.MonthlySettlementService;
import com.subart.settlement.presentation.dto.MonthlySettlementListResponse;
import com.subart.settlement.presentation.dto.MonthlySettlementResponse;
import com.subart.settlement.presentation.dto.SettlementPeriodRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

// 월 정산서 생성과 확정. 운영 작업용 내부 API라 게이트웨이 라우트에는 없다.
// 요청을 서비스에 넘기고 결과를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다
@Tag(name = "월 정산서", description = "한 달 치 배분을 창작자별로 모아 정산서를 만들고 확정한다")
@RestController
@RequestMapping("/internal/settlements/monthly-settlements")
public class MonthlySettlementController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final MonthlySettlementService monthlySettlementService;

    public MonthlySettlementController(MonthlySettlementService monthlySettlementService) {
        this.monthlySettlementService = monthlySettlementService;
    }

    @Operation(operationId = "createMonthlySettlements", summary = "월 정산서 생성", description = """
        그 달 말까지 인식된 `CALCULATED` 배분을 창작자별로 모아 정산서(`DRAFT`)를 만들고, 넣은 배분을 `BATCHED`로 바꾼다.

        - 한 달은 한국 시각으로 1일 00:00부터 다음 달 1일 00:00 전까지다. 지급 예정일은 다음 달 15일이다.
        - 다시 실행해도 된다. 창작자 한 명에 그 달 정산서는 하나이고, `DRAFT` 정산서가 있으면 새로 도착한 배분만 더한다.
        - 이미 확정한(`READY` 이후) 정산서에는 더하지 않는다. 늦게 도착한 배분은 다음 달 정산서에 들어간다.
        - 응답에는 이번 실행이 만들었거나 배분을 더한 정산서만 있다. 넣을 배분이 없으면 빈 목록이다.""")
    @ApiResponse(responseCode = "200", description = "이번 실행이 만들었거나 배분을 더한 정산서",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = MonthlySettlementListResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `SETTLEMENT_PERIOD_NOT_ENDED`: 아직 끝나지 않은 달이다
        - `VALIDATION_FAILED`: `period`가 없다
        - `BAD_REQUEST`: `period`가 `yyyy-MM` 형식이 아니다""",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping
    public MonthlySettlementListResponse create(@Valid @RequestBody SettlementPeriodRequest request) {
        return MonthlySettlementListResponse.of(request.period(), monthlySettlementService.createDrafts(request.period()));
    }

    @Operation(operationId = "confirmMonthlySettlements", summary = "월 정산서 일괄 확정", description = """
        그 달의 `DRAFT` 정산서를 모두 확정(`READY`)한다. 확정한 정산서는 금액과 항목을 바꿀 수 없고 지급 대상이 된다.
        응답에는 이번 실행이 확정한 정산서만 있다. 이미 확정된 정산서는 들어 있지 않다.""")
    @ApiResponse(responseCode = "200", description = "이번 실행이 확정한 정산서",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = MonthlySettlementListResponse.class)))
    @ApiResponse(responseCode = "400", description = "`period`가 없거나(`VALIDATION_FAILED`) `yyyy-MM` 형식이 아니다(`BAD_REQUEST`)",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping("/confirm")
    public MonthlySettlementListResponse confirmAll(@Valid @RequestBody SettlementPeriodRequest request) {
        return MonthlySettlementListResponse.of(request.period(), monthlySettlementService.confirmAll(request.period()));
    }

    @Operation(operationId = "confirmMonthlySettlement", summary = "월 정산서 한 건 확정",
        description = "정산서 한 건을 확정(`READY`)한다. 이미 `READY`면 그대로 돌려준다.")
    @ApiResponse(responseCode = "200", description = "확정된 정산서",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = MonthlySettlementResponse.class)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 정산서가 없다. `code`는 `MONTHLY_SETTLEMENT_NOT_FOUND`",
        content = @Content(mediaType = PROBLEM_JSON))
    @ApiResponse(responseCode = "409", description = "지급 중이거나 지급이 끝났거나 보류된 정산서다. `code`는 `MONTHLY_SETTLEMENT_NOT_CONFIRMABLE`",
        content = @Content(mediaType = PROBLEM_JSON))
    @PostMapping("/{settlementId}/confirm")
    public MonthlySettlementResponse confirm(
            @Parameter(description = "정산서 식별자(UUID)") @PathVariable UUID settlementId) {
        return MonthlySettlementResponse.from(monthlySettlementService.confirm(settlementId));
    }
}
