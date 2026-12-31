package com.subart.user.application.user.dto;

public record RegisterUserCommand(String email, String name, String phoneNumber, String nickname) {
}
