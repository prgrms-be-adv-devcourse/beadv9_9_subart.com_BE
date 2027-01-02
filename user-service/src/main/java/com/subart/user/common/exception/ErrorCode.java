package com.subart.user.common.exception;

import com.subart.common.error.ErrorCategory;

public enum ErrorCode implements com.subart.common.error.ErrorCode {
    INVALID_INPUT(ErrorCategory.INVALID, "C001", "잘못된 요청입니다."),
    INVALID_STATE(ErrorCategory.CONFLICT, "C002", "처리할 수 없는 상태입니다."),
    MEMBER_NOT_FOUND(ErrorCategory.NOT_FOUND, "MEMBER_NOT_FOUND", "회원을 찾을 수 없습니다."),
    CREATOR_NOT_FOUND(ErrorCategory.NOT_FOUND, "CREATOR_NOT_FOUND", "창작자를 찾을 수 없습니다."),
    MEMBER_INACTIVE(ErrorCategory.FORBIDDEN, "MEMBER_INACTIVE", "활동 중인 회원만 로그인할 수 있습니다."),
    TOKEN_SIGNING_UNAVAILABLE(ErrorCategory.UNAVAILABLE, "TOKEN_SIGNING_UNAVAILABLE", "지금은 로그인 토큰을 발급할 수 없습니다.");

    private final ErrorCategory category;
    private final String code;
    private final String message;

    ErrorCode(ErrorCategory category, String code, String message) {
        this.category = category;
        this.code = code;
        this.message = message;
    }

    @Override
    public ErrorCategory category() {
        return category;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public String message() {
        return message;
    }
}
