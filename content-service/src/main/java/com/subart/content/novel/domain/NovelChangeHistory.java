package com.subart.content.novel.domain;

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
// 누가 했는지에 관한 규칙(관리자의 이유, SYSTEM의 id)은 ChangedBy가 지킨다.
@Entity
@Getter
@Immutable // 이력은 고치거나 지우지 않는다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelChangeHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelHistoryTarget targetType;  // 바뀐 대상의 종류

    @Column(nullable = false)
    private Long targetId;                  // 바뀐 대상의 id. 어느 테이블의 id인지는 targetType이 알려 준다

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
    private Long actorUserId;               // 일을 한 사람. user-service users.id. SYSTEM이면 비어 있다

    @Column(columnDefinition = "text")
    private String reason;                  // 이유. 관리자가 했으면 필수

    @Column(nullable = false)
    private UUID correlationId;             // 한 요청에서 생긴 기록을 묶는 id

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant occurredAt;             // 일어난 시각

    // 이력을 만든다. beforeData와 afterData 가운데 하나는 있어야 한다. 새로 만든 것이면 앞이, 지운 것이면 뒤가 비어 있다.
    // 저장은 application의 NovelHistoryRecorder로 한다.
    public static NovelChangeHistory record(NovelHistoryTarget targetType, Long targetId, NovelHistoryAction action,
                                            String beforeData, String afterData, ChangedBy changedBy, UUID correlationId) {
        if (targetType == null || targetId == null || action == null || changedBy == null || correlationId == null)
            throw new IllegalArgumentException("이력의 대상이나 한 일, 한 쪽, 요청 번호가 없음");
        if (beforeData == null && afterData == null)
            throw new IllegalArgumentException("바뀌기 전 값과 바뀐 뒤 값이 모두 없음");

        NovelChangeHistory history = new NovelChangeHistory();
        history.targetType = targetType;
        history.targetId = targetId;
        history.action = action;
        history.beforeData = beforeData;
        history.afterData = afterData;
        history.actorType = changedBy.type();
        history.actorUserId = changedBy.userId();
        history.reason = changedBy.reason();
        history.correlationId = correlationId;
        return history;
    }
}
