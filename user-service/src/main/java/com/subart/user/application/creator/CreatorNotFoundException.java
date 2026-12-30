package com.subart.user.application.creator;

import com.subart.user.common.exception.EntityNotFoundException;
import com.subart.user.common.exception.ErrorCode;

public class CreatorNotFoundException extends EntityNotFoundException {
    public CreatorNotFoundException() {
        super(ErrorCode.CREATOR_NOT_FOUND);
    }
}
