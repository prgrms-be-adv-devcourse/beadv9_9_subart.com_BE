package com.subart.user.common.exception;

import com.subart.common.error.BusinessException;
import com.subart.common.web.ProblemDetailExceptionHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
public class GlobalExceptionHandler extends ProblemDetailExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgument(IllegalArgumentException ex, WebRequest request) {
        return handleBusiness(new BusinessException(ErrorCode.INVALID_INPUT, ex.getMessage()), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Object> handleIllegalState(IllegalStateException ex, WebRequest request) {
        return handleBusiness(new BusinessException(ErrorCode.INVALID_STATE, ex.getMessage()), request);
    }
}
