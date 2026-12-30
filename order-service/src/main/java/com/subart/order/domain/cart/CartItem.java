package com.subart.order.domain.cart;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// 장바구니 항목. 회원이 담은 회차 하나
@Entity
@Table(name = "cart_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private Long unitId;                    // content-service의 회차

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 담은 시각. 저장할 때 채워진다

    public static CartItem create(Long memberId, Long unitId) {
        CartItem item = new CartItem();
        item.memberId = memberId;
        item.unitId = unitId;
        return item;
    }
}
