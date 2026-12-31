package com.subart.user.domain.user;

public final class UserInput {
    // users 테이블의 varchar 길이
    public static final int MAX_LENGTH = 255;
    public static final int NAME_MIN = 1;
    public static final int NAME_MAX = MAX_LENGTH;
    public static final String EMAIL = "[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+";
    public static final String PHONE = "\\+?[0-9]+(?:[ -][0-9]+)*";

    private UserInput() {}

    static void validateAccount(String email, String name, String phoneNumber) {
        if (email == null || email.length() > MAX_LENGTH || !email.matches(EMAIL)) {
            throw new IllegalArgumentException("이메일 형식이 올바르지 않습니다.");
        }
        if (name == null || name.isBlank() || name.length() < NAME_MIN || name.length() > NAME_MAX) {
            throw new IllegalArgumentException("이름은 %d~%d자여야 합니다.".formatted(NAME_MIN, NAME_MAX));
        }
        if (phoneNumber == null || phoneNumber.length() > MAX_LENGTH || !phoneNumber.matches(PHONE)) {
            throw new IllegalArgumentException("전화번호 형식이 올바르지 않습니다.");
        }
    }

    static void validateNickname(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            throw new IllegalArgumentException("닉네임은 필수입니다.");
        }
        if (nickname.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("닉네임은 %d자 이하여야 합니다.".formatted(MAX_LENGTH));
        }
    }
}
