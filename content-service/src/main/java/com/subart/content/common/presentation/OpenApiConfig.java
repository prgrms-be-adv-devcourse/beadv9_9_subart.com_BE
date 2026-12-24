package com.subart.content.common.presentation;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

// OpenAPI 문서의 제목과 설명. 문서(JSON)는 /v3/api-docs, 화면은 /swagger-ui.html에서 본다.
@OpenAPIDefinition(info = @Info(
    title = "Subart content-service API",
    version = "0.0.1",
    description = "콘텐츠(웹소설·음악) 서비스의 HTTP API"))
@Configuration
public class OpenApiConfig {
}
