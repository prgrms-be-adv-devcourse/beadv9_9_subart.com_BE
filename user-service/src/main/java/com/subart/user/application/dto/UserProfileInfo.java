package com.subart.user.application.dto;

import com.subart.user.domain.User;
import com.subart.user.domain.UserStatus;

public record UserProfileInfo(String nickname, UserStatus status) {
    public static UserProfileInfo from(User user) {
        return new UserProfileInfo(user.getProfile().nickname(), user.getStatus());
    }
}
