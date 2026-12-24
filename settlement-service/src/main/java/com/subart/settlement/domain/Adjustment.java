package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

// 조정. 지급이 끝난 배분을 고치지 않고 차액을 따로 남긴다
@Entity
@Table(
        name = "adjustments",
        uniqueConstraints = @UniqueConstraint(columnNames = {"allocation_id", "source_event_key"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Adjustment {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID allocationId;              // 조정 대상. Allocation.id

    @Column(nullable = false, updatable = false)
    private UUID originalPayoutEntryId;     // 원 지급. PayoutEntry.id

    @Column(nullable = false, updatable = false)
    private String sourceEventKey;          // 조정을 만든 원인. 예: REFUND:{refundId}

    @Column(nullable = false, updatable = false)
    private long signedAmount;              // 부호 있는 금액. 0이 아니다

    @Column(nullable = false, updatable = false)
    private String reasonCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdjustmentStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
