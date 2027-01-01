package com.subart.user.application.auth;

import java.time.Instant;

public record IssuedToken(String value, Instant expiresAt) {
}
