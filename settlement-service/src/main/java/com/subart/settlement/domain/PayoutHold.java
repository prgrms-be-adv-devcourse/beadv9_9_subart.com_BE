package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Objects;

// 지급 보류. 환불·신고·권리 분쟁으로 지급을 멈춘 기록
@Entity
@Table(
        name = "payout_hold",
        uniqueConstraints = @UniqueConstraint(columnNames = {"allocation_id", "source_key"}),
        indexes = @Index(columnList = "creator_id, is_active")   // 지급 전 활성 보류 확인
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutHold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다. 저장 전에는 null이다

    @Column(nullable = false, updatable = false)
    private Long paymentId;                 // 보류 원천. 결제 도메인 payments.id

    @Column(updatable = false)
    private Long creatorId;                 // 보류 대상. 비어 있으면 결제 전체 보류

    @Column(updatable = false)
    private Long allocationId;              // 멈춘 배분. Allocation.id. 환불 보류는 항상 채운다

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

    @Column(nullable = false)
    private Instant lastEventAt;            // 마지막으로 반영한 요청·결과가 일어난 시각. 이보다 늦지 않은 것은 반영하지 않는다

    public static final String REASON_REFUND = "REFUND";

    // 환불 요청으로 배분 한 건에 지급 보류를 건다. 창작자는 배분의 창작자를 그대로 복사한다.
    // 배분의 상태는 바꾸지 않는다. 호출하는 쪽이 이어서 allocation.hold()를 부른다.
    // 같은 배분·같은 환불로 두 번 만들어지는 것은 유니크 제약이 막는다
    public static PayoutHold forRefund(Allocation allocation, Long paymentId, Long refundId, Instant occurredAt) {
        Objects.requireNonNull(allocation, "allocation");
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(refundId, "refundId");
        Objects.requireNonNull(occurredAt, "occurredAt");

        PayoutHold hold = new PayoutHold();
        hold.paymentId = paymentId;
        hold.creatorId = allocation.getCreatorId();
        hold.allocationId = allocation.getId();
        hold.sourceKey = refundSourceKey(refundId);
        hold.reasonCode = REASON_REFUND;
        hold.isActive = true;
        hold.lastEventAt = occurredAt;
        return hold;
    }

    // 보류 요청 없이 환불 결과만 온 경우(예치금 환불)에 쓴다.
    // 어느 환불로 배분을 멈췄는지 기록만 남기고, 처음부터 풀린 보류를 만든다.
    // now는 정산이 처리한 시각, occurredAt은 환불 결과가 나온 시각이다
    public static PayoutHold releasedForRefund(Allocation allocation, Long paymentId, Long refundId,
                                               Instant now, Instant occurredAt) {
        Objects.requireNonNull(now, "now");
        PayoutHold hold = forRefund(allocation, paymentId, refundId, occurredAt);
        hold.isActive = false;
        hold.releasedAt = now;
        return hold;
    }

    // 환불 보류의 원천 키. 같은 환불인지 이 값으로 가린다
    public static String refundSourceKey(Long refundId) {
        Objects.requireNonNull(refundId, "refundId");
        return REASON_REFUND + ":" + refundId;
    }

    // 풀린 보류를 다시 건다. 환불이 거절된 뒤 같은 환불로 다시 요청이 왔을 때 쓴다
    public void reactivate(Instant occurredAt) {
        if (isActive) {
            throw new IllegalStateException("이미 보류 중이다");
        }
        advanceTo(occurredAt);
        isActive = true;
        releasedAt = null;
    }

    // 보류 해제. 환불이 성공하든 실패하든 결과가 나오면 해제한다.
    // now는 정산이 해제한 시각, occurredAt은 환불 결과가 나온 시각이다
    public void release(Instant now, Instant occurredAt) {
        Objects.requireNonNull(now, "now");
        if (!isActive) {
            throw new IllegalStateException("이미 해제된 보류다");
        }
        advanceTo(occurredAt);
        isActive = false;
        releasedAt = now;
    }

    // 지난 요청·결과인가. 마지막으로 반영한 것과 시각이 같거나 더 이르면 지난 것이라 반영하지 않는다
    public boolean isStale(Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt");
        return !occurredAt.isAfter(lastEventAt);
    }

    // 이미 보류 중인데 더 새로운 요청이 왔을 때, 보류는 그대로 두고 시각만 옮긴다
    public void touch(Instant occurredAt) {
        advanceTo(occurredAt);
    }

    private void advanceTo(Instant occurredAt) {
        if (isStale(occurredAt)) {
            throw new IllegalStateException("이미 반영한 것보다 늦지 않은 시각이다");
        }
        lastEventAt = occurredAt;
    }
}
