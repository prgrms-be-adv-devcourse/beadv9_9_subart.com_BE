package com.subart.common.error;

import java.util.Objects;

// 업무 규칙에 걸렸을 때 던지는 예외. domain과 application에서 던진다.
// 설명(message)은 응답의 detail로 그대로 나가므로 내부 사정(SQL, 클래스 이름, 다른 회원의 정보)을 넣지 않는다.
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    // 오류 코드의 기본 설명을 쓴다.
    public BusinessException(ErrorCode errorCode) {
        this(errorCode, Objects.requireNonNull(errorCode, "errorCode").message());
    }

    // 상황을 더 구체적으로 알릴 때 설명을 따로 준다.
    public BusinessException(ErrorCode errorCode, String detail) {
        super(detail);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
