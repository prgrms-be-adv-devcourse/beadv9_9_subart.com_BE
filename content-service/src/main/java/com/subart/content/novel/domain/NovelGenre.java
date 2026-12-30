package com.subart.content.novel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// 소설 장르. 운영이 관리하는 기준 정보다. 음악 장르(MusicGenre)와 목록을 함께 쓰지 않는다.
// enum이 아니라 테이블의 행으로 둔다. 운영이 서비스 중에 목록을 바꾸기 때문이다(F-N11).
// 시리즈가 쓰는 장르는 FK가 막아 지울 수 없다. 더 고르지 못하게 하려면 isActive를 끈다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelGenre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 시리즈가 이 값을 가리킨다

    @Column(nullable = false, unique = true, length = 40)
    private String code;                    // 예: romance_fantasy. 화면과 API가 쓰는 이름표. 겹칠 수 없다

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
}
