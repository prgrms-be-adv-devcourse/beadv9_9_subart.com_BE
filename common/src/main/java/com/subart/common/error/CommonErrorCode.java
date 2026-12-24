package com.subart.common.error;

// 어느 서비스에서나 같은 뜻으로 쓰는 오류 코드.
public enum CommonErrorCode implements ErrorCode {

    VALIDATION_FAILED(ErrorCategory.INVALID, "요청 값이 올바르지 않습니다.");

    private final ErrorCategory category;
    private final String message;

    CommonErrorCode(ErrorCategory category, String message) {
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
