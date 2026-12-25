package com.subart.common.web;

import com.subart.common.error.BusinessException;
import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// 서버를 실제로 띄우고 HTTP로 불러서 응답 본문의 모양을 확인한다.
// common을 의존성에 넣는 것만으로 핸들러가 등록되는지(자동 설정)도 함께 확인된다.
class ProblemDetailResponseTest {

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static ConfigurableApplicationContext context;
    private static String baseUrl;

    @BeforeAll
    static void startServer() {
        context = new SpringApplicationBuilder(SampleApp.class)
                .properties("server.port=0", "spring.main.banner-mode=off")     // 0: 비어 있는 포트를 고른다
                .run();
        baseUrl = "http://localhost:" + context.getEnvironment().getProperty("local.server.port");
    }

    @AfterAll
    static void stopServer() {
        context.close();
    }

    @Test
    @DisplayName("성공 응답은 감싸지 않고 그대로 나간다")
    void successIsNotWrapped() throws Exception {
        HttpResponse<String> response = get("/sample/ok");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"value\":\"ok\"}");
    }

    @Test
    @DisplayName("업무 예외는 오류 코드의 종류에 맞는 상태 코드와 code로 나간다")
    void businessException() throws Exception {
        HttpResponse<String> response = get("/sample/conflict");

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(contentType(response)).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"status\":409");
        assertThat(response.body()).contains("\"title\":\"Conflict\"");
        assertThat(response.body()).contains("\"detail\":\"재등록 음원은 책임 고지 확인이 필요합니다.\"");
        assertThat(response.body()).contains("\"instance\":\"/sample/conflict\"");
        assertThat(response.body()).contains("\"code\":\"SAMPLE_ACK_REQUIRED\"");
    }

    @Test
    @DisplayName("업무 예외에 설명을 따로 주면 detail에 그 설명이 나간다")
    void businessExceptionWithDetail() throws Exception {
        HttpResponse<String> response = get("/sample/missing");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("\"detail\":\"트랙을 찾을 수 없습니다. id=42\"");
        assertThat(response.body()).contains("\"code\":\"SAMPLE_NOT_FOUND\"");
    }

    @Test
    @DisplayName("요청 본문 검증 실패는 400과 필드별 errors로 나간다")
    void invalidBody() throws Exception {
        HttpResponse<String> response = post("/sample/artists", "{\"stageName\":\"\",\"genreCodes\":[\"a\",\"b\",\"c\",\"d\"]}");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(contentType(response)).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"VALIDATION_FAILED\"");
        assertThat(response.body()).contains("\"detail\":\"요청 값이 올바르지 않습니다.\"");
        assertThat(response.body()).contains("{\"field\":\"stageName\",\"message\":\"활동명은 비울 수 없습니다.\"}");
        assertThat(response.body()).contains("{\"field\":\"genreCodes\",\"message\":\"장르는 최대 3개까지 고를 수 있습니다.\"}");
    }

    @Test
    @DisplayName("쿼리 파라미터 검증 실패도 같은 모양으로 나간다")
    void invalidParameter() throws Exception {
        HttpResponse<String> response = get("/sample/list?page=0");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"VALIDATION_FAILED\"");
        assertThat(response.body()).contains("{\"field\":\"page\",\"message\":\"페이지는 1부터 시작합니다.\"}");
    }

    @Test
    @DisplayName("읽을 수 없는 본문은 400과 상태 이름 code로 나간다")
    void unreadableBody() throws Exception {
        HttpResponse<String> response = post("/sample/artists", "{이건 JSON이 아니다");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(contentType(response)).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"BAD_REQUEST\"");
    }

    @Test
    @DisplayName("없는 경로는 404와 상태 이름 code로 나간다")
    void unknownPath() throws Exception {
        HttpResponse<String> response = get("/no-such-path");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(contentType(response)).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"NOT_FOUND\"");
        assertThat(response.body()).contains("\"instance\":\"/no-such-path\"");
    }

    @Test
    @DisplayName("허용하지 않는 메서드는 405와 상태 이름 code로 나간다")
    void methodNotAllowed() throws Exception {
        HttpResponse<String> response = post("/sample/ok", "{}");

        assertThat(response.statusCode()).isEqualTo(405);
        assertThat(response.body()).contains("\"code\":\"METHOD_NOT_ALLOWED\"");
    }

    @Test
    @DisplayName("예상하지 못한 예외는 500으로 나가고 내부 사정을 싣지 않는다")
    void unexpectedException() throws Exception {
        HttpResponse<String> response = get("/sample/boom");

        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(contentType(response)).startsWith("application/problem+json");
        assertThat(response.body()).contains("\"code\":\"INTERNAL_ERROR\"");
        assertThat(response.body()).contains("\"detail\":\"서버에서 오류가 발생했습니다.\"");
        assertThat(response.body()).doesNotContain("비밀번호");
    }

    private static HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String contentType(HttpResponse<String> response) {
        return response.headers().firstValue("Content-Type").orElse("");
    }

    // 테스트용 최소 애플리케이션. 핸들러를 직접 등록하지 않는다(자동 설정이 등록해야 한다).
    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(SampleController.class)
    static class SampleApp {
    }

    @RestController
    @RequestMapping("/sample")
    static class SampleController {

        @GetMapping("/ok")
        Map<String, String> ok() {
            return Map.of("value", "ok");
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new BusinessException(SampleErrorCode.SAMPLE_ACK_REQUIRED);
        }

        @GetMapping("/missing")
        void missing() {
            throw new BusinessException(SampleErrorCode.SAMPLE_NOT_FOUND, "트랙을 찾을 수 없습니다. id=42");
        }

        @PostMapping("/artists")
        void createArtist(@Valid @RequestBody CreateArtistRequest request) {
        }

        @GetMapping("/list")
        void list(@RequestParam("page") @Min(value = 1, message = "페이지는 1부터 시작합니다.") int page) {
        }

        @GetMapping("/boom")
        void boom() {
            throw new IllegalStateException("DB 비밀번호가 틀렸습니다");
        }
    }

    record CreateArtistRequest(
            @NotBlank(message = "활동명은 비울 수 없습니다.") String stageName,
            @Size(max = 3, message = "장르는 최대 3개까지 고를 수 있습니다.") List<String> genreCodes) {
    }

    enum SampleErrorCode implements ErrorCode {
        SAMPLE_ACK_REQUIRED(ErrorCategory.CONFLICT, "재등록 음원은 책임 고지 확인이 필요합니다."),
        SAMPLE_NOT_FOUND(ErrorCategory.NOT_FOUND, "대상을 찾을 수 없습니다.");

        private final ErrorCategory category;
        private final String message;

        SampleErrorCode(ErrorCategory category, String message) {
            this.category = category;
            this.message = message;
        }

        @Override
        public String code() {
            return name();
        }

        @Override
        public ErrorCategory category() {
            return category;
        }

        @Override
        public String message() {
            return message;
        }
    }
}
