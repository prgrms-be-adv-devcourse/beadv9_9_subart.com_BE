package com.subart.user.domain.creator;

import com.subart.user.domain.user.Role;
import com.subart.user.domain.user.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

@Entity
@Table(name = "creator")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Creator {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true, updatable = false)
    private Long userId;

    // 작품별 소유권 검사는 콘텐츠 서비스에서 이 창작자의 ID로 수행한다.
    public boolean canPublishAndSell(Long memberId, UserStatus status, Set<Role> roles) {
        return userId.equals(memberId) && status == UserStatus.ACTIVE && roles.contains(Role.CREATOR);
    }

    public static Creator register(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("회원 ID는 필수입니다.");
        }
        Creator creator = new Creator();
        creator.userId = userId;
        return creator;
    }
}
