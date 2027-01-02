package com.subart.user.presentation.auth;

import com.subart.user.application.auth.AuthService;
import com.subart.user.presentation.auth.dto.MockLoginRequest;
import com.subart.user.presentation.auth.dto.TokenResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// 소셜 로그인이 생기기 전에 통합 테스트(#232)에서 쓰는 임시 로그인(#184 댓글).
// 비밀번호 없이 누구로든 로그인되므로 local 프로필에서만 켠다. 그 밖에서는 주소가 없어 404다.
// 소셜 로그인이 생기면 지운다.
@Profile("local")
@RestController
@RequiredArgsConstructor
public class MockLoginController {
    private final AuthService auth;

    @PostMapping("/auth/mock/login")
    public TokenResponse login(@Valid @RequestBody MockLoginRequest request) {
        return TokenResponse.from(auth.issueAccessToken(request.memberId()));
    }
}
