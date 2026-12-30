package com.subart.content.novel.presentation;

import com.subart.content.common.presentation.dto.ProblemResponse;
import com.subart.content.novel.application.NovelUnitQueryService;
import com.subart.content.novel.presentation.dto.UnitSaleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 다른 서비스가 회차를 묻는 API. 독자와 작가가 쓰는 API와 나눠 둔다.
// 게이트웨이에 /internal 라우트를 넣지 않는다. 그래서 밖에서는 부를 수 없고 로그인도 확인하지 않는다.
@Tag(name = "소설 회차(서비스 사이)", description = "다른 서비스가 부르는 회차 API. 게이트웨이로는 부를 수 없다")
@RestController
@RequestMapping("/internal/contents/units")
@RequiredArgsConstructor
public class NovelUnitInternalController {

    private static final int MAX_UNITS = 50;    // 한 번에 물을 수 있는 회차 수. 한 주문에 담을 수 있는 수와 같다(order-service)

    private final NovelUnitQueryService novelUnitQueryService;

    @Operation(operationId = "findUnitSales", summary = "회차 판매 정보 조회", description = """
        order-service가 주문을 만들기 전에 부른다. 여러 회차를 한 번에 묻는다. 예: `?unitIds=101&unitIds=102`
        - 없는 회차는 오류로 답하지 않고 결과에서 뺀다. 모두 없으면 빈 배열이다.
        - 작성 중이거나 내린 회차, 무료 회차는 `onSale`을 false로 답한다. 가격은 이때도 있다.
        - 조회하다 오류가 나면 일부만 답하지 않고 요청 전체를 500으로 답한다.""")
    @ApiResponse(responseCode = "200", description = "찾은 회차의 판매 정보. 회차 식별자 순서")
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 회차가 없거나 50개를 넘는다
        - `BAD_REQUEST`: `unitIds`가 없거나 숫자가 아니다""",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping
    public List<UnitSaleResponse> findSales(
            @Parameter(description = "회차 식별자. 1개부터 50개까지", example = "101")
            @RequestParam @Size(min = 1, max = MAX_UNITS) List<@NotNull Long> unitIds) {
        return novelUnitQueryService.findSales(unitIds).stream()
            .map(UnitSaleResponse::from)
            .toList();
    }
}
