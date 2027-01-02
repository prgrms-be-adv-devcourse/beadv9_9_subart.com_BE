package com.subart.content.novel.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// 열람 자격. order-service에 있는 대여 이용권의 사본이다. 읽을 때마다 order-service에 묻지 않으려고 둔다.
// 원본의 이벤트로만 만들고 바꾼다. 이미 반영한 순번보다 작거나 같은 이벤트는 반영하지 않고 false를 돌려준다.
// 같은 회차를 다시 대여하면 이용권이 새로 생기므로 자격도 새로 만든다.
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelReadingEligibility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false, updatable = false, unique = true)
    private Long rentalEntitlementId;       // 원본 이용권. order-service rental_entitlement.id

    @Column(nullable = false, updatable = false)
    private Long userId;                    // 대여한 회원. user-service users.id

    @Column(nullable = false, updatable = false)
    private Long unitId;                    // 대여한 회차. NovelUnit.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NovelEligibilityStatus status;  // 자격 상태

    @Column(nullable = false, updatable = false)
    private Instant grantedAt;              // 이용권이 생긴 시각

    @Column(nullable = false, updatable = false)
    private Instant startsAt;               // 대여 기간의 시작. 결제한 시각이다

    @Column(nullable = false, updatable = false)
    private Instant endsAt;                 // 대여 기간의 끝. order-service가 정한 값을 그대로 쓴다

    @Column
    private Instant suspendedAt;            // 마지막으로 열람을 멈춘 시각. 되돌려도 지우지 않는다

    @Column
    private Instant revokedAt;              // 회수한 시각

    @Column
    private Instant firstDeliveredAt;       // 본문을 처음 보낸 시각. 이 값이 있으면 독자가 요청하는 환불은 할 수 없다

    @Column(nullable = false)
    private long lastEventSequence;         // 마지막으로 반영한 원본의 순번

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    // 이용권이 생겼다. 바로 읽을 수 있다.
    public static NovelReadingEligibility grant(Long rentalEntitlementId, Long userId, Long unitId,
                                                Instant grantedAt, Instant startsAt, Instant endsAt, long sequence) {
        if (rentalEntitlementId == null)
            throw new IllegalArgumentException("이용권이 없음");
        if (userId == null)
            throw new IllegalArgumentException("이용권을 가진 회원이 없음: " + rentalEntitlementId);
        if (unitId == null)
            throw new IllegalArgumentException("대여한 회차가 없음: " + rentalEntitlementId);
        if (grantedAt == null)
            throw new IllegalArgumentException("이용권이 생긴 시각이 없음: " + rentalEntitlementId);
        if (startsAt == null)
            throw new IllegalArgumentException("대여 기간의 시작이 없음: " + rentalEntitlementId);
        if (endsAt == null)
            throw new IllegalArgumentException("대여 기간의 끝이 없음: " + rentalEntitlementId);
        if (!endsAt.isAfter(startsAt))
            throw new IllegalArgumentException("대여 기간의 끝이 시작보다 늦어야 함: " + rentalEntitlementId);

        NovelReadingEligibility eligibility = new NovelReadingEligibility();
        eligibility.rentalEntitlementId = rentalEntitlementId;
        eligibility.userId = userId;
        eligibility.unitId = unitId;
        eligibility.status = NovelEligibilityStatus.ACTIVE;
        eligibility.grantedAt = grantedAt;
        eligibility.startsAt = startsAt;
        eligibility.endsAt = endsAt;
        eligibility.lastEventSequence = sequence;
        return eligibility;
    }

    // PG가 환불을 거절해 이용권이 되돌아왔다. 멈췄던 열람을 다시 연다. 회수한 자격은 되살리지 않는다.
    public boolean restore(long sequence) {
        if (isStale(sequence) || status == NovelEligibilityStatus.REVOKED)
            return false;
        status = NovelEligibilityStatus.ACTIVE;
        lastEventSequence = sequence;
        return true;
    }

    // 환불이 끝났거나 회차를 내려 이용권을 회수했다. 이 뒤로는 읽을 수 없다.
    public boolean revoke(Instant revokedAt, long sequence) {
        if (revokedAt == null)
            throw new IllegalArgumentException("회수한 시각이 없음");
        if (isStale(sequence) || status == NovelEligibilityStatus.REVOKED)
            return false;
        status = NovelEligibilityStatus.REVOKED;
        this.revokedAt = revokedAt;
        lastEventSequence = sequence;
        return true;
    }

    private boolean isStale(long sequence) {
        return sequence <= lastEventSequence;
    }
}
