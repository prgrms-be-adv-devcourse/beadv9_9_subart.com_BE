package com.subart.content.music.domain;

import com.subart.content.common.domain.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicGenre extends AssignedIdEntity<String> {
    @Id
    @Column(length = 40)
    private String code;

    @Column(nullable = false, unique = true, length = 60)
    private String displayName;

    @Column(nullable = false)
    private short sortOrder;                // 선택 목록 표시 순서. 작은 값이 먼저

    @Column(nullable = false)
    private boolean isActive = true;        // 새로 고를 수 있는지. 꺼도 이미 붙은 값은 그대로 둔다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Override
    public String getId() {
        return code;                        // AssignedIdEntity<>를 위해 getId() 제공해야 함.
    }
}
