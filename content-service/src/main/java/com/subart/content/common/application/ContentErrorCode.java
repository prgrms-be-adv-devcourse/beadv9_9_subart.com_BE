package com.subart.content.common.application;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;

// content-service 안에서 도메인(music, novel)이 함께 쓰는 오류 코드.
// 모든 서비스가 같은 뜻으로 쓰는 것은 common 모듈의 CommonErrorCode에, 한 도메인만 쓰는 것은 그 도메인의 오류 코드에 둔다.
public enum ContentErrorCode implements ErrorCode {

    CREATOR_REQUIRED(ErrorCategory.FORBIDDEN, "창작자만 할 수 있습니다.");

    private final ErrorCategory category;
    private final String message;

    ContentErrorCode(ErrorCategory category, String message) {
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
