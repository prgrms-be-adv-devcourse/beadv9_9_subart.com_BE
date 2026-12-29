package com.subart.order.domain.cart;

import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

// 장바구니 항목. 회원이 담은 회차 하나
@Entity
@Table(name = "cart_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

    @Id
    private UUID id = UuidV7.generate();    // DB에서 읽을 때는 JPA가 저장된 값으로 덮어쓴다

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 담은 시각

    public static CartItem create(UUID memberId, UUID unitId) {
        CartItem item = new CartItem();
        item.memberId = memberId;
        item.unitId = unitId;
        item.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);  // DB의 정밀도에 맞춰 담을 때와 조회할 때의 값이 같게 한다
        return item;
    }
}
