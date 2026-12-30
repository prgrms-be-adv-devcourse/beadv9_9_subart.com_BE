package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

// 조정. 지급이 끝난 배분을 고치지 않고 차액을 따로 남긴다
@Entity
@Table(
        name = "adjustment",
        uniqueConstraints = @UniqueConstraint(columnNames = {"allocation_id", "source_event_key"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Adjustment extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID allocationId;              // 조정 대상. Allocation.id

    @Column(nullable = false, updatable = false)
    private UUID originalPayoutEntryId;     // 원 지급. PayoutEntry.id

    @Column(nullable = false, updatable = false)
    private String sourceEventKey;          // 조정을 만든 원인. 예: REFUND:{refundId}

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal signedAmount;        // 부호 있는 금액. 0이 아니다

    @Column(nullable = false, updatable = false)
    private String reasonCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdjustmentStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public static final String REASON_REFUND = "REFUND";

    // 지급이 끝난 배분이 환불됐을 때, 지급한 창작자 몫만큼 음수 조정을 만든다.
    // MVP에서는 부르는 곳이 없다. 지급된 배분의 환불 요청은 거절한다. 분쟁처럼 정책을 벗어난 환불을 다룰 때 쓴다.
    // 배분은 SETTLED로 두고 이 조정으로 되돌린다. 같은 환불로 두 번 만들어지는 것은 유니크 제약이 막는다
    public static Adjustment forRefund(Allocation allocation, PayoutEntry originalPayoutEntry, Long refundId) {
        Objects.requireNonNull(allocation, "allocation");
        Objects.requireNonNull(originalPayoutEntry, "originalPayoutEntry");
        Objects.requireNonNull(refundId, "refundId");
        if (allocation.getStatus() != AllocationStatus.SETTLED) {
            throw new IllegalArgumentException("지급이 끝난 배분만 조정할 수 있다: " + allocation.getStatus());
        }
        if (originalPayoutEntry.getEntryType() != PayoutEntryType.TRANSFER) {
            throw new IllegalArgumentException("원 지급은 이체 기록이어야 한다: " + originalPayoutEntry.getEntryType());
        }
        BigDecimal signedAmount = allocation.getCreatorAmount().negate();
        if (signedAmount.signum() == 0) {
            throw new IllegalArgumentException("조정 금액은 0일 수 없다");
        }

        Adjustment adjustment = new Adjustment();
        adjustment.id = UuidV7.generate();
        adjustment.allocationId = allocation.getId();
        adjustment.originalPayoutEntryId = originalPayoutEntry.getId();
        adjustment.sourceEventKey = REASON_REFUND + ":" + refundId;
        adjustment.signedAmount = signedAmount;
        adjustment.reasonCode = REASON_REFUND;
        adjustment.status = AdjustmentStatus.OPEN;
        return adjustment;
    }
}
