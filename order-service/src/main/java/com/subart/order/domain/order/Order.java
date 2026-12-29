package com.subart.order.domain.order;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

// 주문 한 건. 여러 회차를 묶는다
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneId.of("Asia/Seoul"));
    private static final String ORDER_NO_CHARS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";    // 헷갈리는 I, L, O, U를 뺐다
    private static final SecureRandom RANDOM = new SecureRandom();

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

    // 결제 대기 주문을 만든다. itemPrices는 주문할 항목들의 가격이다
    public static Order create(UUID memberId, List<BigDecimal> itemPrices) {
        Order order = new Order();
        order.memberId = memberId;
        order.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);     // DB의 정밀도에 맞춘다
        order.orderNo = newOrderNo(order.createdAt);
        order.totalAmount = itemPrices.stream().reduce(Amounts.ZERO, BigDecimal::add);
        order.status = OrderStatus.PENDING;
        return order;
    }

    // 한국 날짜와 무작위 8자리. 예: 20261229-7K3M9QXT
    private static String newOrderNo(Instant createdAt) {
        StringBuilder orderNo = new StringBuilder(ORDER_NO_DATE.format(createdAt)).append('-');
        for (int i = 0; i < 8; i++)
            orderNo.append(ORDER_NO_CHARS.charAt(RANDOM.nextInt(ORDER_NO_CHARS.length())));
        return orderNo.toString();
    }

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
