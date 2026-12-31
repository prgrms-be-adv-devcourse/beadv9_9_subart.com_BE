package com.subart.content.novel.domain;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;

// 소설 도메인의 오류 코드. 응답의 code로 나가므로 한 번 내보낸 이름은 바꾸지 않는다.
// 소설만 쓰는 것을 둔다. content-service의 도메인이 함께 쓰는 것은 ContentErrorCode에, 모든 서비스가 쓰는 것은 CommonErrorCode에 있다.
public enum NovelErrorCode implements ErrorCode {

    RENTAL_PRICE_INVALID(ErrorCategory.INVALID, "대여 가격은 100원 이상 1,000원 이하이고 1원 단위여야 합니다.");

    private final ErrorCategory category;
    private final String message;

    NovelErrorCode(ErrorCategory category, String message) {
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
