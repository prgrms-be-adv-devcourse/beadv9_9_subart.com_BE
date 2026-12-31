package com.subart.user.domain.user;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record UserProfile(@Column(nullable = false) String nickname) {
    public UserProfile {
        UserInput.validateNickname(nickname);
    }
}
