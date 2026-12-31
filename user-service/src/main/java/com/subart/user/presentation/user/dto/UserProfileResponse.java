package com.subart.user.presentation.user.dto;

import com.subart.user.application.user.dto.UserProfileInfo;
import com.subart.user.domain.user.UserStatus;

public record UserProfileResponse(String nickname, UserStatus status) {
    public static UserProfileResponse from(UserProfileInfo info) {
        return new UserProfileResponse(info.nickname(), info.status());
    }
}
