package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

// 지급 원장. 성공한 이체와 상계를 한 줄씩 남긴다. 추가만 하고 고치지 않는다
@Entity
@Table(
        name = "payout_entries",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "payout_request_id"),
                @UniqueConstraint(columnNames = "adjustment_id")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutEntry {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID monthlySettlementId;       // MonthlySettlement.id

    @Column(updatable = false)
    private UUID payoutRequestId;           // TRANSFER일 때. PayoutRequest.id

    @Column(updatable = false)
    private UUID adjustmentId;              // OFFSET일 때. Adjustment.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PayoutEntryType entryType;

    @Column(nullable = false, updatable = false)
    private long signedAmount;              // 부호 있는 금액

    @Column(nullable = false, updatable = false)
    private Instant occurredAt;             // 발생 시각
}
