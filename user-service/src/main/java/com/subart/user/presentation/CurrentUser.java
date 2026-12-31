package com.subart.user.presentation;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;

import java.security.Principal;

public final class CurrentUser {
    private CurrentUser() {}

    public static Long id(Principal principal) {
        if (principal == null) {
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);
        }
        try {
            return Long.valueOf(principal.getName());
        } catch (NumberFormatException ex) {
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);
        }
    }
}
