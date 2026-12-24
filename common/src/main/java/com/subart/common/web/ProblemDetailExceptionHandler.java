package com.subart.common.web;

import com.subart.common.error.BusinessException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.List;

// 컨트롤러에서 나온 예외를 RFC 9457 Problem Details 본문으로 바꾼다.
// Spring MVC가 직접 내는 오류(400, 404, 405 등)는 부모 클래스가 같은 형식으로 만들고, 여기서는 code와 errors를 덧붙인다.
@RestControllerAdvice
public class ProblemDetailExceptionHandler extends ResponseEntityExceptionHandler {

    // 업무 규칙에 걸린 경우. 오류 코드의 종류가 상태 코드를 정한다.
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Object> handleBusiness(BusinessException ex, WebRequest request) {
        ProblemDetail problem = ProblemDetails.of(ex);
        return handleExceptionInternal(ex, problem, new HttpHeaders(), HttpStatusCode.valueOf(problem.getStatus()), request);
    }

    // 예상하지 못한 예외. 원인은 로그에만 남기고 응답에는 정해진 문구만 싣는다.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        logger.error("처리하지 못한 예외", ex);
        return handleExceptionInternal(ex, ProblemDetails.ofUnexpected(), new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    // @Valid가 붙은 요청 본문의 검증 실패.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> errors = new ArrayList<>();
        for (ObjectError error : ex.getBindingResult().getAllErrors()) {
            errors.add(toViolation(error));
        }
        return handleExceptionInternal(ex, ProblemDetails.ofValidation(errors), headers, status, request);
    }

    // 경로 변수나 쿼리 파라미터에 붙은 제약(@Min, @NotBlank 등)의 검증 실패.
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors parameterErrors) {
                // @Valid가 붙은 객체 파라미터: 필드별 오류가 들어 있다
                for (ObjectError error : parameterErrors.getAllErrors()) {
                    errors.add(toViolation(error));
                }
            } else {
                String name = nameOf(result.getMethodParameter());
                result.getResolvableErrors().forEach(error -> errors.add(new FieldViolation(name, error.getDefaultMessage())));
            }
        }
        return handleExceptionInternal(ex, ProblemDetails.ofValidation(errors), headers, status, request);
    }

    // 모든 오류 응답이 지나는 곳. Spring이 직접 만든 본문에도 code와 instance(요청 경로)를 붙인다.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem) {
            ProblemDetails.addCodeIfAbsent(problem);
            if (request instanceof ServletWebRequest servletRequest) {
                ProblemDetails.addInstanceIfAbsent(problem, servletRequest.getRequest().getRequestURI());
            }
        }
        return response;
    }

    // 파라미터 이름. 애너테이션에 적은 이름이 먼저이고, 없으면 컴파일러가 남긴 이름(-parameters)을 쓴다.
    private static String nameOf(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        String name = parameter.getParameterName();
        return name != null ? name : "arg" + parameter.getParameterIndex();
    }

    private static FieldViolation toViolation(ObjectError error) {
        String name = error instanceof FieldError fieldError ? fieldError.getField() : error.getObjectName();
        return new FieldViolation(name, error.getDefaultMessage());
    }
}
