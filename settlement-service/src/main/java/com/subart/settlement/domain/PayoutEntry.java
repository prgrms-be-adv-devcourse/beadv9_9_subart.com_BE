package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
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
public class PayoutEntry extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID monthlySettlementId;       // MonthlySettlement.id

    @Column(updatable = false)
    private UUID payoutRequestId;           // TRANSFER일 때. PayoutRequest.id

    @Column(updatable = false)
    private UUID adjustmentId;              // OFFSET일 때. Adjustment.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PayoutEntryType entryType;

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal signedAmount;        // 부호 있는 금액

    @Column(nullable = false, updatable = false)
    private Instant occurredAt;             // 발생 시각

    // 성공한 이체 한 건을 원장에 기록한다. 정산서·금액은 지급 요청의 값을 그대로 복사한다.
    // 원장은 만든 뒤에 고치지 않는다
    public static PayoutEntry transfer(PayoutRequest payoutRequest, Instant occurredAt) {
        Objects.requireNonNull(payoutRequest, "payoutRequest");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (payoutRequest.getStatus() != PayoutRequestStatus.SUCCEEDED) {
            throw new IllegalArgumentException("성공하지 않은 지급 요청은 원장에 기록할 수 없다: " + payoutRequest.getStatus());
        }

        PayoutEntry entry = new PayoutEntry();
        entry.id = UuidV7.generate();
        entry.monthlySettlementId = payoutRequest.getMonthlySettlementId();
        entry.payoutRequestId = payoutRequest.getId();
        entry.entryType = PayoutEntryType.TRANSFER;
        entry.signedAmount = payoutRequest.getRequestedAmount();
        entry.occurredAt = occurredAt;
        return entry;
    }
}
