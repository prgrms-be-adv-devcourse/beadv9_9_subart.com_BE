package com.subart.order.presentation;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.common.web.ProblemDetailExceptionHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

// 요청한 회원을 알리는 memberId 헤더가 없으면 401(LOGIN_REQUIRED)로 답한다. Spring의 기본 처리는 400이다.
// memberId는 로그인 헤더가 팀에서 정해지기 전까지 쓰는 임시 헤더다. 컨트롤러는 @RequestHeader UUID memberId로 받는다.
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)  // 공통 처리(ProblemDetailExceptionHandler)보다 먼저 본다
@RequiredArgsConstructor
class MemberHeaderExceptionHandler {

    private final ProblemDetailExceptionHandler commonHandler;

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<Object> handleMissingHeader(MissingRequestHeaderException ex, WebRequest request) throws Exception {
        if ("memberId".equalsIgnoreCase(ex.getHeaderName()))
            return commonHandler.handleBusiness(new BusinessException(CommonErrorCode.LOGIN_REQUIRED), request);
        return commonHandler.handleException(ex, request);
    }
}
