package com.subart.user.application.auth;

// 로그인한 회원에게 줄 액세스 토큰을 만든다. 구현은 infrastructure.auth의 JWT 발급기다.
public interface AccessTokenIssuer {

    IssuedToken issue(Long memberId, TokenRole role);
}
