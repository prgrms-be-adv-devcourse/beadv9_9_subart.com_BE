package com.subart.user.presentation.user;

import com.subart.user.application.user.UserService;
import com.subart.user.presentation.user.dto.RegisterUserRequest;
import com.subart.user.presentation.user.dto.UserProfileResponse;
import com.subart.user.presentation.user.dto.UserResponse;

import com.subart.user.presentation.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // 회원 생성. 소셜 로그인 가입이 생기기 전까지 서버 안에서만 부른다(게이트웨이 라우트에 없다).
    @PostMapping("/internal/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(
        @Valid @RequestBody RegisterUserRequest request
    ) {
        return UserResponse.from(userService.register(request.toCommand()));
    }

    @GetMapping("/users/me")
    public UserProfileResponse getMyProfile(
        @RequestHeader(name = CurrentUser.HEADER, required = false) Long memberId
    ) {
        return UserProfileResponse.from(userService.getMyProfile(CurrentUser.id(memberId)));
    }
}
