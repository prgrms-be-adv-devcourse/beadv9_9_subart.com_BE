package com.subart.content.novel.domain;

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

// 소설 장르. 운영이 관리하는 기준 정보다. 음악 장르(MusicGenre)와 목록을 함께 쓰지 않는다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelGenre extends AssignedIdEntity<String> {

    @Id
    @Column(length = 40)
    private String code;                    // 예: romance_fantasy. 한번 정하면 바꾸지 않는다

    @Column(nullable = false, unique = true, length = 60)
    private String displayName;             // 화면에 보이는 이름. 예: 로맨스 판타지

    @Column(nullable = false)
    private short sortOrder;                // 선택 목록 표시 순서. 작은 값이 먼저

    @Column(nullable = false)
    private boolean isActive = true;        // 새로 고를 수 있는지. 지우지 않고 끈다

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Override
    public String getId() {
        return code;                        // AssignedIdEntity가 식별자를 물을 때 code를 준다
    }
}
