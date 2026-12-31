package com.subart.user.presentation.user.dto;

import com.subart.user.application.user.dto.UserInfo;

// 서버 안에서 부르는 응답이므로 이메일·이름·전화번호를 담지 않는다(#184).
public record UserResponse(Long id) {
    public static UserResponse from(UserInfo info) {
        return new UserResponse(info.id());
    }
}
