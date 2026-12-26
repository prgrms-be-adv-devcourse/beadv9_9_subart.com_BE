package com.subart.content.common.presentation;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.common.web.ProblemDetailExceptionHandler;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

// 요청한 사람을 알리는 헤더가 없으면 401(LOGIN_REQUIRED)로 답한다.
// Spring의 기본 처리는 필수 헤더가 없을 때 400이다. 누가 요청했는지 모르는 것은 입력 오류가 아니라 로그인이 안 된 것이어서 바꾼다.
// 다른 헤더가 없을 때는 공통 처리에 그대로 넘겨 400이 나간다.
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)  // 공통 처리(ProblemDetailExceptionHandler)보다 먼저 본다
class RequesterHeaderExceptionHandler {

    private final ProblemDetailExceptionHandler commonHandler;

    RequesterHeaderExceptionHandler(ProblemDetailExceptionHandler commonHandler) {
        this.commonHandler = commonHandler;
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<Object> handleMissingHeader(MissingRequestHeaderException ex, WebRequest request) throws Exception {
        if (RequesterHeader.CREATOR_ID.equalsIgnoreCase(ex.getHeaderName())) {
            return commonHandler.handleBusiness(new BusinessException(CommonErrorCode.LOGIN_REQUIRED), request);
        }
        return commonHandler.handleException(ex, request);
    }
}
