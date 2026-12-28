package com.subart.order.domain.cart;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// 장바구니 항목. 회원이 담은 회차 하나
@Entity
@Table(name = "cart_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 담은 시각
}
