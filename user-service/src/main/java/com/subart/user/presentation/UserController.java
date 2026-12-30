package com.subart.user.presentation;

import com.subart.common.error.BusinessException;
import com.subart.common.error.CommonErrorCode;
import com.subart.user.application.UserService;
import com.subart.user.common.response.ApiResponse;
import com.subart.user.presentation.dto.RegisterUserRequest;
import com.subart.user.presentation.dto.UserProfileResponse;
import com.subart.user.presentation.dto.UserResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // 회원 생성
    // 운영 환경에서는 내부 호출만 허용해야 함
    @PostMapping("/user")
    public ApiResponse<UserResponse> register(
        @RequestBody RegisterUserRequest request
    ) {
        return ApiResponse.ok(
            UserResponse.from(
                userService.register(request.toCommand())
            )
        );
    }

    @GetMapping("/users/me")
    public UserProfileResponse getMyProfile(Principal principal) {
        if (principal == null) {
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);
        }
        Long userId;
        try {
            userId = Long.valueOf(principal.getName());
        } catch (NumberFormatException ex) {
            throw new BusinessException(CommonErrorCode.LOGIN_REQUIRED);
        }
        return UserProfileResponse.from(userService.getMyProfile(userId));
    }

    // 회원 ID로 조회
    @GetMapping("/user/{userId}")
    public ApiResponse<UserResponse> getUser(
        @PathVariable Long userId
    ) {
        return ApiResponse.ok(
            UserResponse.from(
                userService.getUser(userId)
            )
        );
    }
}
