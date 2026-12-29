package com.subart.content.novel.domain;

import com.subart.content.common.domain.AssignedIdEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

// 변경 이력. 소설 데이터를 바꾼 쓰기를 바뀐 데이터와 같은 트랜잭션으로 남긴다.
// 이력은 데이터를 바꾸는 서비스가 그 쓰기와 함께 저장한다. 저장에 실패하면 변경도 취소된다(BR-N40).
// beforeData와 afterData에 원고 본문, 개인정보, 토큰은 넣지 않는다(BR-N43).
// 아래 규칙 넷은 지금은 DB의 CHECK가 지킨다. 이력을 만드는 메서드와 자바 쪽 검사는
// 처음 이력을 남기는 시리즈 등록 기능에서 넣는다.
//   - 관리자가 했으면 이유가 있다(공백뿐인 이유는 CHECK가 막지 못하므로 자바에서 막는다)
//   - targetId와 targetCode 가운데 하나만 채운다
//   - beforeData와 afterData 가운데 하나는 있다
//   - SYSTEM이면 actorUserId가 없고, 그 밖에는 있다
@Entity
@Getter
@Immutable // 이력은 고치거나 지우지 않는다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelChangeHistory extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelHistoryTarget targetType;  // 바뀐 대상의 종류

    @Column
    private UUID targetId;                  // 대상의 id. 장르와 태그가 아니면 이 값을 채운다

    @Column(length = 40)
    private String targetCode;              // 대상의 코드. 장르와 태그는 이 값을 채운다. targetId와 둘 가운데 하나만 채운다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelHistoryAction action;      // 한 일

    @JdbcTypeCode(SqlTypes.JSON)
    @Column
    private String beforeData;              // 바뀌기 전 값(JSON). 새로 만들었으면 비어 있다

    @JdbcTypeCode(SqlTypes.JSON)
    @Column
    private String afterData;               // 바뀐 뒤 값(JSON). 지웠으면 비어 있다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelHistoryActor actorType;    // 일을 한 쪽의 종류

    @Column
    private UUID actorUserId;               // 일을 한 사람. user-service users.id. SYSTEM이면 비어 있다

    @Column(columnDefinition = "text")
    private String reason;                  // 이유. 관리자가 했으면 필수

    @Column(nullable = false)
    private UUID correlationId;             // 한 요청에서 생긴 기록을 묶는 id

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant occurredAt;             // 일어난 시각
}
