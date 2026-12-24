package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

// 지급 요청. 지급사에 보내는 이체 요청 한 건
@Entity
@Table(
        name = "payout_requests",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "adjustment_id"),
                @UniqueConstraint(columnNames = "obligation_key"),
                @UniqueConstraint(columnNames = "provider_request_key"),
                @UniqueConstraint(columnNames = "provider_transfer_id")
        },
        indexes = @Index(columnList = "status")   // 지급 재처리: FAILED, UNKNOWN 지급 요청 조회
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutRequest {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID monthlySettlementId;       // MonthlySettlement.id

    @Column(updatable = false)
    private UUID adjustmentId;              // 양수 조정 지급일 때만. Adjustment.id

    @Column(nullable = false, updatable = false)
    private String obligationKey;           // 지급 의무 키. 예: SETTLEMENT:{정산서 id}

    @Column(nullable = false)
    private String providerRequestKey;      // 지급사 멱등 키

    @Column
    private String providerTransferId;      // 지급사 이체 ID. 이체가 성공하면 받는다

    @Column(nullable = false, updatable = false)
    private long requestedAmount;           // 요청 금액

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayoutRequestStatus status;

    @Column(nullable = false)
    private Instant requestedAt;            // 요청 시각

    @Version
    @Column(nullable = false)
    private long version;                   // 낙관적 잠금
}
