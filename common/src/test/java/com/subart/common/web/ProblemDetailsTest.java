package com.subart.common.web;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.common.error.ErrorCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailsTest {

    @Test
    @DisplayName("오류의 종류마다 상태 코드가 정해져 있다")
    void mapsCategoryToStatus() {
        assertThat(ProblemDetails.statusOf(ErrorCategory.INVALID)).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(ProblemDetails.statusOf(ErrorCategory.UNAUTHENTICATED)).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(ProblemDetails.statusOf(ErrorCategory.FORBIDDEN)).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(ProblemDetails.statusOf(ErrorCategory.NOT_FOUND)).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(ProblemDetails.statusOf(ErrorCategory.CONFLICT)).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ProblemDetails.statusOf(ErrorCategory.RATE_LIMITED)).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(ProblemDetails.statusOf(ErrorCategory.UNAVAILABLE)).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    @DisplayName("업무 예외는 상태 코드, 설명, code를 담는다")
    void buildsFromBusinessException() {
        ProblemDetail problem = ProblemDetails.of(new BusinessException(CommonErrorCode.VALIDATION_FAILED, "가격은 100원 이상이어야 합니다."));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("가격은 100원 이상이어야 합니다.");
        assertThat(problem.getProperties().get("code")).isEqualTo("VALIDATION_FAILED");
    }

    @Test
    @DisplayName("입력값 오류는 errors에 필드별 오류를 담는다")
    void buildsValidationProblem() {
        List<FieldViolation> errors = List.of(new FieldViolation("genreCodes", "최대 3개까지 고를 수 있습니다."));

        ProblemDetail problem = ProblemDetails.ofValidation(errors);

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getProperties().get("code")).isEqualTo("VALIDATION_FAILED");
        assertThat(problem.getProperties().get("errors")).isEqualTo(errors);
    }

    @Test
    @DisplayName("code가 없는 본문에는 상태 이름을 code로 붙이고, 있으면 그대로 둔다")
    void addsCodeOnlyWhenAbsent() {
        ProblemDetail fromSpring = ProblemDetail.forStatus(HttpStatus.METHOD_NOT_ALLOWED);
        ProblemDetail fromBusiness = ProblemDetails.ofUnexpected();

        ProblemDetails.addCodeIfAbsent(fromSpring);
        ProblemDetails.addCodeIfAbsent(fromBusiness);

        assertThat(fromSpring.getProperties().get("code")).isEqualTo("METHOD_NOT_ALLOWED");
        assertThat(fromBusiness.getProperties().get("code")).isEqualTo("INTERNAL_ERROR");
    }

    @Test
    @DisplayName("instance가 비어 있으면 요청 경로를 넣고, 있으면 그대로 둔다")
    void addsInstanceOnlyWhenAbsent() {
        ProblemDetail empty = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        ProblemDetail filled = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        filled.setInstance(URI.create("/already"));

        ProblemDetails.addInstanceIfAbsent(empty, "/music/artists/1");
        ProblemDetails.addInstanceIfAbsent(filled, "/music/artists/1");

        assertThat(empty.getInstance()).isEqualTo(URI.create("/music/artists/1"));
        assertThat(filled.getInstance()).isEqualTo(URI.create("/already"));
    }
}
