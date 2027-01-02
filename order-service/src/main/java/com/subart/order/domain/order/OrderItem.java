package com.subart.order.domain.order;

import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

// 주문 항목. 주문 안의 회차 하나이고 환불 단위다
@Entity
@Table(name = "order_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(nullable = false, updatable = false)
    private Long memberId;                  // 주문한 회원. 결제 대기 항목의 중복을 막는 유니크 인덱스에 쓴다

    @Column(nullable = false, updatable = false)
    private Long unitId;                    // content-service의 회차

    @Column(nullable = false, updatable = false)
    private Long creatorId;                 // 주문 시점의 창작자

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal price;               // 주문 시점의 가격

    @Column(nullable = false, updatable = false)
    private long durationSeconds;           // 주문 시점의 대여 시간(초)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderItemStatus status;

    private Instant endsAt;                 // 대여가 끝나는 시각. 결제가 확정될 때 채운다

    // 주문(Order.create)을 거쳐서만 만든다. 상태를 바꾸는 메서드도 Order만 부른다
    static OrderItem create(Order order, OrderLine line) {
        if (line.price().signum() <= 0)
            throw new IllegalArgumentException("회차 가격은 0보다 커야 함: " + line.price());
        if (line.durationSeconds() <= 0)
            throw new IllegalArgumentException("대여 시간은 0보다 커야 함: " + line.durationSeconds());

        OrderItem item = new OrderItem();
        item.order = order;
        item.memberId = order.getMemberId();
        item.unitId = line.unitId();
        item.creatorId = line.creatorId();
        item.price = Amounts.normalize(line.price(), "회차 가격");
        item.durationSeconds = line.durationSeconds();
        item.status = OrderItemStatus.PENDING;
        return item;
    }

    // 결제가 확정됐다. 상태와 대여가 끝나는 시각을 함께 채워야 DB의 CHECK(ck_order_item_ends_at)를 지킨다
    void markPaid(Instant approvedAt) {
        Instant rentalEndsAt = approvedAt.plusSeconds(durationSeconds);
        changeStatus(OrderItemStatus.PENDING, OrderItemStatus.PAID);
        endsAt = rentalEndsAt;
    }

    // 결제가 확정된 시각. 끝나는 시각을 markPaid에서 이 시각으로 계산했으므로 거꾸로 구한다. 결제된 적이 없는 항목에는 부르지 않는다
    Instant paidAt() {
        return endsAt.minusSeconds(durationSeconds);
    }

    // 결제되지 않고 끝났다
    void cancel() {
        changeStatus(OrderItemStatus.PENDING, OrderItemStatus.CANCELED);
    }

    // 환불이 완료됐다. 대여가 끝나는 시각은 그대로 둔다
    void markRefunded() {
        changeStatus(OrderItemStatus.PAID, OrderItemStatus.REFUNDED);
    }

    private void changeStatus(OrderItemStatus from, OrderItemStatus next) {
        if (status != from)
            throw new IllegalStateException("주문 항목 상태를 " + status + "에서 " + next + "(으)로 바꿀 수 없음: " + id);
        status = next;
    }
}
