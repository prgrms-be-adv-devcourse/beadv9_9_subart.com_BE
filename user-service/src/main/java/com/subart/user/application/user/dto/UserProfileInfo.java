package com.subart.user.application.user.dto;

import com.subart.user.domain.user.User;
import com.subart.user.domain.user.UserStatus;

public record UserProfileInfo(String nickname, UserStatus status) {
    public static UserProfileInfo from(User user) {
        return new UserProfileInfo(user.getProfile().nickname(), user.getStatus());
    }
}
