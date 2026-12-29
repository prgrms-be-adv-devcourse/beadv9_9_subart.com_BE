package com.subart.content.common.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// OpenAPI 문서에만 쓰는 오류 응답의 모양. 실제 본문은 common 모듈이 만든다(README "공통 오류 응답").
// 컨트롤러의 @ApiResponse에서 schema로 가리킨다. 코드에서 이 타입을 만들지 않는다.
@Schema(name = "ProblemResponse", description = "오류 응답. RFC 9457 Problem Details에 code와 errors를 덧붙인 형식이다. Content-Type은 application/problem+json")
public record ProblemResponse(
    @Schema(description = "HTTP 상태의 이름", example = "Conflict") String title,
    @Schema(description = "HTTP 상태 코드", example = "409") int status,
    @Schema(description = "사람이 읽는 설명. 문구는 바뀔 수 있으므로 분기에 쓰지 않는다", example = "같은 활동명의 아티스트가 이미 있습니다.") String detail,
    @Schema(description = "요청 경로", example = "/music/artists") String instance,
    @Schema(description = "오류 코드. 화면과 다른 서비스는 이 값으로 분기한다. 한 번 정한 값은 바꾸지 않는다", example = "ARTIST_NAME_DUPLICATED") String code,
    @Schema(description = "입력값 오류의 목록. code가 VALIDATION_FAILED일 때만 있다", nullable = true) List<FieldViolation> errors
) {

    @Schema(name = "ProblemFieldViolation", description = "입력값 오류 하나")
    public record FieldViolation(
        @Schema(description = "틀린 항목의 이름", example = "name") String field,
        @Schema(description = "틀린 이유", example = "공백일 수 없습니다") String message
    ) {
    }
}
