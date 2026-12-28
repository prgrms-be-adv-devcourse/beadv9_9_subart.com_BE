package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Objects;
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
public class PayoutHold extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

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

    public static final String REASON_REFUND = "REFUND";

    // 환불 요청으로 지급 보류를 건다. creatorId가 비어 있으면 결제 전체를 보류한다.
    // 같은 결제·같은 환불로 두 번 만들어지는 것은 유니크 제약이 막는다
    public static PayoutHold forRefund(UUID paymentId, UUID creatorId, UUID refundId) {
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(refundId, "refundId");

        PayoutHold hold = new PayoutHold();
        hold.id = UuidV7.generate();
        hold.paymentId = paymentId;
        hold.creatorId = creatorId;
        hold.sourceKey = REASON_REFUND + ":" + refundId;
        hold.reasonCode = REASON_REFUND;
        hold.isActive = true;
        return hold;
    }

    // 보류 해제. 환불이 성공하든 실패하든 결과가 나오면 해제한다
    public void release(Instant now) {
        Objects.requireNonNull(now, "now");
        if (!isActive) {
            throw new IllegalStateException("이미 해제된 보류다");
        }
        isActive = false;
        releasedAt = now;
    }
}
