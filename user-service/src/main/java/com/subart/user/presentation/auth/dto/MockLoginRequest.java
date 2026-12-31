package com.subart.user.presentation.auth.dto;

import jakarta.validation.constraints.NotNull;

public record MockLoginRequest(@NotNull Long memberId) {
}
