package com.subart.order.domain.entitlement;

import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// 대여 이용권. 결제된 주문 항목 하나에 하나씩 생긴다. 만료는 endsAt, 회수는 revokedAt으로 판단한다
@Entity
@Table(name = "rental_entitlement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RentalEntitlement {

    @Id
    private UUID id = UuidV7.generate();    // DB에서 읽을 때는 JPA가 저장된 값으로 덮어쓴다

    @Column(nullable = false, updatable = false)
    private UUID orderItemId;               // OrderItem.id

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private Instant startsAt;               // 결제 확정 시각

    @Column(nullable = false, updatable = false)
    private Instant endsAt;                 // startsAt + 대여 시간

    private Instant firstReadAt;            // 처음 읽은 시각. 비어 있으면 미열람

    private Instant revokedAt;              // 환불로 회수한 시각. 환불이 거절되면 비운다
}
