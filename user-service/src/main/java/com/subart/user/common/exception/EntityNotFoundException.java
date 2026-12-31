package com.subart.user.common.exception;

import com.subart.common.error.BusinessException;

public class EntityNotFoundException extends BusinessException {

    public EntityNotFoundException(ErrorCode code) {
        super(code);
    }
}
