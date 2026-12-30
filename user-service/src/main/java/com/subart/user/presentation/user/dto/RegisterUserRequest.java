package com.subart.user.presentation.user.dto;

import com.subart.user.application.user.dto.RegisterUserCommand;
import lombok.NonNull;

public record RegisterUserRequest(
        @NonNull String email,
        @NonNull String name,
        @NonNull String phoneNumber,
        @NonNull String nickname
) {
    public RegisterUserCommand toCommand() {
        return new RegisterUserCommand(email, name, phoneNumber, nickname);
    }
}
