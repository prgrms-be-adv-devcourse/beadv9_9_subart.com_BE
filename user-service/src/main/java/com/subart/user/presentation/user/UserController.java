package com.subart.user.presentation.user;

import com.subart.user.application.user.UserService;
import com.subart.user.presentation.user.dto.RegisterUserRequest;
import com.subart.user.presentation.user.dto.UserProfileResponse;
import com.subart.user.presentation.user.dto.UserResponse;

import com.subart.user.presentation.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // 회원 생성
    // 운영 환경에서는 내부 호출만 허용해야 함
    @PostMapping("/users")
    public UserResponse register(
        @Valid @RequestBody RegisterUserRequest request
    ) {
        return UserResponse.from(userService.register(request.toCommand()));
    }

    @GetMapping("/users/me")
    public UserProfileResponse getMyProfile(Principal principal) {
        return UserProfileResponse.from(userService.getMyProfile(CurrentUser.id(principal)));
    }

    // 회원 ID로 조회
    @GetMapping("/users/{userId}")
    public UserResponse getUser(
        @PathVariable Long userId
    ) {
        return UserResponse.from(userService.getUser(userId));
    }
}
