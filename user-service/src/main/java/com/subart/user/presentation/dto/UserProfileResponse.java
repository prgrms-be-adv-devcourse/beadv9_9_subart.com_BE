package com.subart.user.presentation.dto;

import com.subart.user.application.dto.UserProfileInfo;
import com.subart.user.domain.UserStatus;

public record UserProfileResponse(String nickname, UserStatus status) {
    public static UserProfileResponse from(UserProfileInfo info) {
        return new UserProfileResponse(info.nickname(), info.status());
    }
}
