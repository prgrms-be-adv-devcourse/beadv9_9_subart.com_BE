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

// 소설 태그. 작품의 소재와 분위기를 나타내는 말의 목록이다. 운영이 관리하고 작가는 목록에서 고르기만 한다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelTag extends AssignedIdEntity<String> {

    @Id
    @Column(length = 40)
    private String code;                    // 예: regression. 한번 정하면 바꾸지 않는다

    @Column(nullable = false, unique = true, length = 60)
    private String displayName;             // 화면에 보이는 이름. 예: 회귀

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
