package com.subart.order.domain.order;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 주문 항목. 주문 안의 회차 하나이고 환불 단위다
@Entity
@Table(name = "order_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    private UUID id = UuidV7.generate();    // DB에서 읽을 때는 JPA가 저장된 값으로 덮어쓴다

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // 주문한 회원. 결제 대기 항목의 중복을 막는 유니크 인덱스에 쓴다

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private UUID creatorId;                 // 주문 시점의 창작자

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal price;               // 주문 시점의 가격

    @Column(nullable = false, updatable = false)
    private long durationSeconds;           // 주문 시점의 대여 시간(초)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderItemStatus status;

    private Instant endsAt;                 // 대여가 끝나는 시각. 결제가 확정될 때 채운다
}
