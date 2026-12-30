package com.subart.user.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String phoneNumber;

    @Embedded
    private UserProfile profile;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    private User(String email, String name, String phoneNumber, String nickname) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("이메일은 필수입니다.");
        }
        this.profile = new UserProfile(nickname);
        this.status = UserStatus.ACTIVE;
        this.email = email;
        this.name = name;
        this.phoneNumber = phoneNumber;
    }

    public static User register(String email, String name, String phoneNumber, String nickname) {
        return new User(email, name, phoneNumber, nickname);
    }

    public void changeNickname(String nickname) {
        this.profile = new UserProfile(nickname);
    }

    public void updateProfile(String name, String phoneNumber) {
        this.name = name;
        this.phoneNumber = phoneNumber;
    }
}
