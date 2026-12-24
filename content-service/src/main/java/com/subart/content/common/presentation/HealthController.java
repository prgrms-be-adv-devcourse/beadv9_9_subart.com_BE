package com.subart.content.common.presentation;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

// API 문서화 예시. 새 API는 이 파일의 모양을 따른다.
// @Tag로 묶음을, @Operation으로 무엇을 하는지를, @ApiResponse로 응답 코드의 뜻을, 응답 record의 @Schema로 필드의 뜻을 적는다.
@Tag(name = "기본", description = "도메인에 속하지 않는 기본 API")
@RestController
public class HealthController {

    private final String serviceName;

    public HealthController(@Value("${spring.application.name}") String serviceName) {
        this.serviceName = serviceName;
    }

    @Operation(
        summary = "서비스 상태 확인",
        description = "서비스가 요청을 받을 수 있는지 확인한다. DB 연결 상태는 /actuator/health가 알려 준다.")
    @ApiResponse(responseCode = "200", description = "요청을 받을 수 있다")
    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse(serviceName, "UP", Instant.now());
    }

    @Schema(description = "서비스 상태")
    public record HealthResponse(
        @Schema(description = "서비스 이름", example = "content-service") String service,
        @Schema(description = "상태", example = "UP") String status,
        @Schema(description = "확인한 시각(UTC)", example = "2026-12-24T00:00:00Z") Instant checkedAt
    ) {
    }
}
