package com.subart.content.novel.presentation;

import com.subart.content.common.presentation.dto.ProblemResponse;
import com.subart.content.novel.application.NovelUnitContentService;
import com.subart.content.novel.application.view.NovelUnitContentView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// 독자가 회차의 본문(EPUB)을 받는 API(F-N09). 보내도 되는지는 NovelUnitContentService가 판단한다.
// memberId는 게이트웨이가 로그인을 확인하고 채우는 헤더다. 로그인하지 않은 요청에는 없다. 무료 회차는 없어도 보낸다.
@Tag(name = "소설 본문", description = "독자가 회차의 본문을 읽는다")
@RestController
@RequiredArgsConstructor
public class NovelUnitContentController {

    private static final String EPUB = "application/epub+zip";
    private static final String UNIT_VERSION_ID = "Unit-Version-Id";

    private final NovelUnitContentService novelUnitContentService;

    @Operation(operationId = "readUnitContent", summary = "회차 본문 읽기", description = """
        공개된 버전의 EPUB 파일을 그대로 보낸다.
        - 무료 회차는 로그인하지 않아도 받는다.
        - 유료 회차는 대여 기간이 남은 회원만 받는다. 처음 받는 순간부터 그 대여는 환불할 수 없다.
        - 작가가 내렸거나 관리자가 중단한 회차는 대여 기간이 남아 있어도 404다.
        - 응답을 저장해 두지 않도록 `Cache-Control: no-store`를 붙인다.""")
    @ApiResponse(responseCode = "200", description = "EPUB 파일",
        headers = @Header(name = UNIT_VERSION_ID, description = "보낸 원고 버전의 식별자. 읽던 위치를 저장할 때 함께 보낸다",
            schema = @Schema(type = "integer", format = "int64", example = "9002")),
        content = @Content(mediaType = EPUB, schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "400", description = "`unitId`나 `memberId`가 숫자가 아니다. `code`는 `BAD_REQUEST`",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "401", description = "유료 회차인데 로그인하지 않았다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "403", description = """
        유료 회차를 읽을 수 없는 회원이다. `code`로 구분한다.
        - `RENTAL_REQUIRED`: 유효한 대여가 없다. 대여한 적이 없거나 환불 등으로 회수됐다
        - `RENTAL_NOT_STARTED`: 대여 기간이 아직 시작하지 않았다. 잠시 뒤 다시 요청한다
        - `RENTAL_EXPIRED`: 대여 기간이 끝났다
        - `RENTAL_SUSPENDED`: 환불을 처리하고 있어 열람을 멈췄다""",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "회차가 없거나, 아직 공개되지 않았거나, 내린 회차다. `code`는 `UNIT_NOT_FOUND`",
        content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemResponse.class)))
    @GetMapping("/units/{unitId}/content")
    public ResponseEntity<Resource> read(
            @Parameter(description = "회차 식별자", example = "9002")
            @PathVariable Long unitId,
            @Parameter(description = "요청한 회원의 식별자. 게이트웨이가 채운다. 로그인하지 않았으면 없다", example = "43")
            @RequestHeader(required = false) Long memberId) {
        NovelUnitContentView content = novelUnitContentService.read(unitId, memberId);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(EPUB))
            .cacheControl(CacheControl.noStore())
            .header(UNIT_VERSION_ID, String.valueOf(content.unitVersionId()))
            .body(content.file());
    }
}
