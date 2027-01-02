package com.subart.user.domain.user;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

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

    @Getter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role[] roles = {Role.USER};

    private User(String email, String name, String phoneNumber, String nickname) {
        UserInput.validateAccount(email, name, phoneNumber);
        this.profile = new UserProfile(nickname);
        this.status = UserStatus.ACTIVE;
        this.email = email;
        this.name = name;
        this.phoneNumber = phoneNumber;
    }

    public static User register(String email, String name, String phoneNumber, String nickname) {
        return new User(email, name, phoneNumber, nickname);
    }

    public Set<Role> rolesSnapshot() {
        return Set.copyOf(Arrays.asList(roles));
    }

    public boolean hasRole(Role role) {
        return Arrays.asList(roles).contains(role);
    }

    public void becomeCreator() {
        if (status != UserStatus.ACTIVE) {
            throw new IllegalStateException("활성 회원만 창작자가 될 수 있습니다.");
        }
        if (!hasRole(Role.CREATOR)) {
            grant(Role.CREATOR);
        }
    }

    public void revokeCreatorRole() {
        roles = Arrays.stream(roles).filter(role -> role != Role.CREATOR).toArray(Role[]::new);
    }

    // 다른 역할은 그대로 두고 더한다. EnumSet은 선언 순서로 돌므로 저장 순서가 늘 같다.
    private void grant(Role role) {
        EnumSet<Role> granted = EnumSet.copyOf(Arrays.asList(roles));
        granted.add(role);
        roles = granted.toArray(Role[]::new);
    }

    public void changeNickname(String nickname) {
        this.profile = new UserProfile(nickname);
    }

//    public void updateProfile(String name, String phoneNumber) {
//        this.name = name;
//        this.phoneNumber = phoneNumber;
//    }
}
