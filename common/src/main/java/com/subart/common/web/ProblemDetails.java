package com.subart.common.web;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.util.List;
import java.util.Map;

// 오류를 Problem Details 본문으로 만드는 규칙을 한곳에 모았다. 표준 필드에 code와 errors를 덧붙인다.
final class ProblemDetails {

    static final String CODE = "code";                          // 프런트와 다른 서비스가 분기하는 값
    static final String ERRORS = "errors";                      // 입력값 오류 목록
    static final String INTERNAL_ERROR_CODE = "INTERNAL_ERROR";
    static final String INTERNAL_ERROR_DETAIL = "서버에서 오류가 발생했습니다.";

    private ProblemDetails() {
    }

    // 오류의 종류를 상태 코드로 바꾼다.
    static HttpStatus statusOf(ErrorCategory category) {
        return switch (category) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }

    // 업무 예외. 상태 코드는 오류 코드의 종류에서, detail은 예외의 설명에서 온다.
    static ProblemDetail of(BusinessException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusOf(errorCode.category()), ex.getMessage());
        problem.setProperty(CODE, errorCode.code());
        return problem;
    }

    // 입력값 오류. 어떤 필드가 왜 틀렸는지를 errors에 싣는다.
    static ProblemDetail ofValidation(List<FieldViolation> errors) {
        ErrorCode errorCode = CommonErrorCode.VALIDATION_FAILED;
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusOf(errorCode.category()), errorCode.message());
        problem.setProperty(CODE, errorCode.code());
        problem.setProperty(ERRORS, errors);
        return problem;
    }

    // 예상하지 못한 예외. 내부 사정이 새지 않게 정해진 문구만 내보낸다.
    static ProblemDetail ofUnexpected() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_DETAIL);
        problem.setProperty(CODE, INTERNAL_ERROR_CODE);
        return problem;
    }

    // Spring이 직접 만든 오류(없는 경로 404, 허용하지 않는 메서드 405 등)에는 code가 없다. 상태 이름을 code로 붙인다.
    static void addCodeIfAbsent(ProblemDetail problem) {
        Map<String, Object> properties = problem.getProperties();
        if (properties != null && properties.containsKey(CODE)) {
            return;
        }
        HttpStatus status = HttpStatus.resolve(problem.getStatus());
        problem.setProperty(CODE, status != null ? status.name() : "HTTP_" + problem.getStatus());
    }

    // instance에 요청 경로를 넣는다. Spring 7은 이 값을 채워 주지 않는다. 이미 있으면 그대로 둔다.
    static void addInstanceIfAbsent(ProblemDetail problem, String requestPath) {
        if (problem.getInstance() != null || requestPath == null) {
            return;
        }
        try {
            problem.setInstance(URI.create(requestPath));
        } catch (IllegalArgumentException ignored) {
            // URI로 읽을 수 없는 경로면 instance 없이 내보낸다
        }
    }
}
