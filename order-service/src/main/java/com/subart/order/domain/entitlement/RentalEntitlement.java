package com.subart.order.domain.entitlement;

import com.subart.common.id.UuidV7;
import com.subart.order.domain.AssignedIdEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// 대여 이용권의 원본. 결제된 주문 항목 하나에 하나씩 생긴다. 만료는 endsAt, 회수는 revokedAt으로 판단한다
@Entity
@Table(name = "rental_entitlement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RentalEntitlement extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID orderItemId;               // OrderItem.id

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private Instant startsAt;               // 결제 확정 시각

    @Column(nullable = false, updatable = false)
    private Instant endsAt;                 // startsAt + 주문 항목의 대여 시간. OrderItem.endsAt과 같다

    private Instant firstReadAt;            // 본문이 처음 나간 시각. content-service가 알려 주면 채운다. 화면 안내용이다

    private Instant revokedAt;              // 환불로 회수한 시각. 회수하지 않았으면 비어 있다

    @Column(nullable = false)
    private long eventSequence;             // 마지막으로 알린 이벤트의 순번. 만들 때의 이벤트가 1번이다

    // 결제가 확정된 주문 항목의 이용권을 만든다. 대여는 결제가 확정된 시각에 시작한다.
    public static RentalEntitlement create(UUID orderItemId, UUID memberId, UUID unitId, Instant paidAt, long durationSeconds) {
        if (orderItemId == null || memberId == null || unitId == null || paidAt == null)
            throw new IllegalArgumentException("주문 항목, 회원, 회차, 결제 확정 시각은 필수");
        if (durationSeconds <= 0)
            throw new IllegalArgumentException("대여 시간은 0보다 커야 함");

        RentalEntitlement entitlement = new RentalEntitlement();
        entitlement.id = UuidV7.generate();
        entitlement.orderItemId = orderItemId;
        entitlement.memberId = memberId;
        entitlement.unitId = unitId;
        entitlement.startsAt = paidAt;
        entitlement.endsAt = paidAt.plusSeconds(durationSeconds);
        entitlement.eventSequence = 1;
        return entitlement;
    }
}
