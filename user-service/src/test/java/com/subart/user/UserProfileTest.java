package com.subart.user;

import com.subart.user.application.dto.UserProfileInfo;
import com.subart.user.domain.User;
import com.subart.user.domain.UserStatus;
import com.subart.user.presentation.dto.UserProfileResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileTest {
    private final User user = User.register("a@example.com", "이름", "01012345678", "처음");

    @Test
    void replacesProfileAndKeepsAccountStatus() {
        var original = user.getProfile();
        user.changeNickname("변경");
        assertNotSame(original, user.getProfile());
        assertEquals("처음", original.nickname());
        assertEquals("변경", user.getProfile().nickname());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
    }

    @Test
    void invalidNicknameLeavesProfileIntact() {
        var original = user.getProfile();
        assertThrows(IllegalArgumentException.class, () -> user.changeNickname(null));
        assertThrows(IllegalArgumentException.class, () -> user.changeNickname("  "));
        assertSame(original, user.getProfile());
    }

    @Test
    void profileResponseContainsOnlyNicknameAndStatus() {
        var mapper = new ObjectMapper();
        var response = UserProfileResponse.from(UserProfileInfo.from(user));
        assertEquals(mapper.readTree("""
            {"nickname":"처음","status":"ACTIVE"}
            """), mapper.valueToTree(response));
    }
}
