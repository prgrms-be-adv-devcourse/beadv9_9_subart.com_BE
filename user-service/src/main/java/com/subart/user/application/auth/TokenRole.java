package com.subart.user.application.auth;

import com.subart.user.domain.user.Role;
import com.subart.user.domain.user.User;

// 토큰의 role 값. 게이트웨이는 /admin/**에서 이 값만 본다(#184).
// 창작자인지는 토큰에 넣지 않는다. 필요한 서비스가 /internal/members/{memberId}/creator로 묻는다.
public enum TokenRole {
    USER,
    ADMIN;

    public static TokenRole of(User user) {
        return user.hasRole(Role.ADMIN) ? ADMIN : USER;
    }
}
