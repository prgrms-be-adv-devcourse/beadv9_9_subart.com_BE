package com.subart.order.domain.cart;

import com.subart.common.id.UuidV7;
import com.subart.order.domain.AssignedIdEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

// 장바구니 항목. 회원이 담은 회차 하나
@Entity
@Table(name = "cart_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem extends AssignedIdEntity<UUID> {

    @Id
    private UUID id = UuidV7.generate();    // DB에서 읽을 때는 JPA가 저장된 값으로 덮어쓴다

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private UUID unitId;                    // content-service의 회차

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 담은 시각. 저장할 때 채워진다

    public static CartItem create(UUID memberId, UUID unitId) {
        CartItem item = new CartItem();
        item.memberId = memberId;
        item.unitId = unitId;
        return item;
    }
}
