package com.subart.user.application.dto;

public record RegisterUserCommand(String email, String name, String phoneNumber, String nickname) {
}
