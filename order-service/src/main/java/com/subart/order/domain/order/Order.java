package com.subart.order.domain.order;

import com.subart.common.error.BusinessException;
import com.subart.common.money.Amounts;
import com.subart.common.order.OrderLimits;
import com.subart.common.time.TimeZones;
import com.subart.order.domain.OrderErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// 주문 한 건. 여러 회차를 묶는다.
// 애그리거트 루트다. 항목은 여기의 메서드로만 만들고 바꾼다
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    private static final DateTimeFormatter ORDER_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(TimeZones.KOREA);
    private static final String ORDER_NO_CHARS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";    // 헷갈리는 I, L, O, U를 뺐다
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration REFUND_PERIOD = Duration.ofHours(72);     // 결제가 확정된 뒤 환불을 요청할 수 있는 기간. 대여 시간과 값이 같지만 따로 정한 것이다

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long memberId;                  // user-service의 회원

    @Column(nullable = false, updatable = false)
    private String orderNo;                 // 고객에게 보이는 주문번호

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal totalAmount;         // 항목 가격의 합

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;              // 주문 시각

    // 주문 항목. 주문과 함께 저장된다
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("unitId")
    private List<OrderItem> items = new ArrayList<>();

    // 결제 대기 주문을 항목과 함께 만든다. 합계는 항목 가격으로 계산한다
    public static Order create(Long memberId, List<OrderLine> lines) {
        if (lines.isEmpty())
            throw new IllegalArgumentException("주문할 회차가 없음");
        if (lines.size() > OrderLimits.MAX_UNITS)
            throw new IllegalArgumentException("한 주문의 회차는 최대 " + OrderLimits.MAX_UNITS + "개임: " + lines.size());
        if (lines.stream().map(OrderLine::unitId).distinct().count() != lines.size())
            throw new IllegalArgumentException("한 주문에 같은 회차가 두 번 들어 있음");

        Order order = new Order();
        order.memberId = memberId;
        order.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);     // DB의 정밀도에 맞춘다
        order.orderNo = newOrderNo(order.createdAt);
        order.status = OrderStatus.PENDING;
        lines.forEach(line -> order.items.add(OrderItem.create(order, line)));
        order.totalAmount = order.items.stream().map(OrderItem::getPrice).reduce(Amounts.ZERO, BigDecimal::add);
        return order;
    }

    // 한국 날짜와 무작위 8자리. 예: 20261229-7K3M9QXT
    private static String newOrderNo(Instant createdAt) {
        StringBuilder orderNo = new StringBuilder(ORDER_NO_DATE.format(createdAt)).append('-');
        for (int i = 0; i < 8; i++)
            orderNo.append(ORDER_NO_CHARS.charAt(RANDOM.nextInt(ORDER_NO_CHARS.length())));
        return orderNo.toString();
    }

    // 읽기 전용이다. 클래스의 @Getter가 만드는 getter를 대신한다
    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    // 회차 구성과 가격이 모두 같은지. 같으면 새로 주문하지 않고 이 주문을 다시 쓴다
    public boolean hasSameUnitsAndPrices(List<OrderLine> lines) {
        Map<Long, BigDecimal> prices = lines.stream().collect(Collectors.toMap(OrderLine::unitId, OrderLine::price));
        return items.size() == lines.size() && items.stream().allMatch(item -> {
            BigDecimal price = prices.get(item.getUnitId());
            return price != null && price.compareTo(item.getPrice()) == 0;
        });
    }

    // 결제가 확정됐다. 항목도 함께 바꾸고 대여가 끝나는 시각을 채운다
    public void markPaid(Instant approvedAt) {
        changeFromPending(OrderStatus.PAID);
        items.forEach(item -> item.markPaid(approvedAt));
    }

    // 결제가 거절·만료됐거나 겹치는 새 주문으로 교체됐다. 항목도 함께 취소한다
    public void markFailed() {
        changeFromPending(OrderStatus.FAILED);
        items.forEach(OrderItem::cancel);
    }

    // 환불을 요청할 항목을 받은 순서대로 돌려준다. 하나라도 환불할 수 없으면 전체를 거절한다.
    // 이미 읽은 회차인지는 여기서 알 수 없다. 결제가 content-service에 열람 정지를 요청할 때 확인한다
    public List<OrderItem> getRefundableItems(List<Long> orderItemIds, Instant now) {
        return orderItemIds.stream().map(orderItemId -> {
            OrderItem item = findItem(orderItemId)
                    .orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND));
            if (item.getStatus() != OrderItemStatus.PAID)
                throw new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_REFUNDABLE);
            if (now.isAfter(item.paidAt().plus(REFUND_PERIOD)))
                throw new BusinessException(OrderErrorCode.REFUND_PERIOD_EXPIRED);
            return item;
        }).toList();
    }

    private Optional<OrderItem> findItem(Long orderItemId) {
        return items.stream().filter(item -> orderItemId.equals(item.getId())).findFirst();
    }

    private void changeFromPending(OrderStatus next) {
        if (status != OrderStatus.PENDING)
            throw new IllegalStateException("주문 상태를 " + status + "에서 " + next + "(으)로 바꿀 수 없음: " + id);
        status = next;
    }
}
