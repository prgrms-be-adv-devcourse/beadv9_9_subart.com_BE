package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

// 지급 보류. 환불·신고·권리 분쟁으로 지급을 멈춘 기록
@Entity
@Table(
        name = "payout_holds",
        uniqueConstraints = @UniqueConstraint(columnNames = {"payment_id", "source_key"}),
        indexes = @Index(columnList = "creator_id, is_active")   // 지급 전 활성 보류 확인
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutHold {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID paymentId;                 // 보류 원천. 결제 도메인 payments.id

    @Column(updatable = false)
    private UUID creatorId;                 // 보류 대상. 비어 있으면 결제 전체 보류

    @Column(nullable = false, updatable = false)
    private String sourceKey;               // REFUND:{id}, REPORT:{id}, RIGHTS:{id}

    @Column(nullable = false, updatable = false)
    private String reasonCode;

    @Column(nullable = false)
    private boolean isActive;               // 보류 중이면 true

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column
    private Instant releasedAt;             // 해제 시각
}
