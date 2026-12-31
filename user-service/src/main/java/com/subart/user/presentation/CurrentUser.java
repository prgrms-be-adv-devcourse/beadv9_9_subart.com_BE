package com.subart.user.presentation;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;

public final class CurrentUser {
    // 게이트웨이가 JWT를 확인한 뒤 채우는 회원 id 헤더(#184). 밖에서 보낸 값은 게이트웨이가 지운다.
    // 숫자가 아니면 Spring이 400(BAD_REQUEST)으로 답한다.
    public static final String HEADER = "memberId";

    private CurrentUser() {}

    public static Long id(Long memberId) {
        if (memberId == null) {
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);
        }
        return memberId;
    }
}
