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

// 주문 한 건. 여러 회차를 묶는다
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    private UUID id = UuidV7.generate();    // DB에서 읽을 때는 JPA가 저장된 값으로 덮어쓴다

    @Column(nullable = false, updatable = false)
    private UUID memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private String orderNo;                 // 고객에게 보이는 주문번호

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal totalAmount;         // 항목 가격의 합

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 주문 시각

    // 결제가 확정됐다. 항목은 OrderItem.markPaid로 함께 바꾼다
    public void markPaid() {
        changeFromPending(OrderStatus.PAID);
    }

    // 결제가 거절·만료됐거나 겹치는 새 주문으로 교체됐다. 항목은 OrderItem.cancel로 함께 바꾼다
    public void markFailed() {
        changeFromPending(OrderStatus.FAILED);
    }

    private void changeFromPending(OrderStatus next) {
        if (status != OrderStatus.PENDING)
            throw new IllegalStateException("주문 상태를 " + status + "에서 " + next + "(으)로 바꿀 수 없음: " + id);
        status = next;
    }
}
