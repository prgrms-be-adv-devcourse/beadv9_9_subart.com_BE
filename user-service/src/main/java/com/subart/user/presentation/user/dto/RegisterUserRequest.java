package com.subart.user.presentation.user.dto;

import com.subart.user.application.user.dto.RegisterUserCommand;
import com.subart.user.domain.user.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterUserRequest(
        @NotBlank @Size(max = UserInput.MAX_LENGTH) @Pattern(regexp = UserInput.EMAIL) String email,
        @NotBlank @Size(min = UserInput.NAME_MIN, max = UserInput.NAME_MAX) String name,
        @NotBlank @Size(max = UserInput.MAX_LENGTH) @Pattern(regexp = UserInput.PHONE) String phoneNumber,
        @NotBlank @Size(max = UserInput.MAX_LENGTH) String nickname
) {
    public RegisterUserCommand toCommand() {
        return new RegisterUserCommand(email, name, phoneNumber, nickname);
    }
}
