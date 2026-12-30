package com.subart.order.application.event;

import com.subart.common.money.Amounts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

// 회차 결제가 확정됐다고 정산에 알리는 외부 이벤트의 본문. 결제 하나에 하나를 보낸다.
// 아직 보내는 곳이 없다. outbox_event가 생기면 PaymentResultListener가 기록한다.
// 식별자는 Long이다. 주문의 엔터티는 아직 UUID지만 서비스 사이의 식별자를 Long으로 바꾸기로 해서 형식을 먼저 맞췄다
public record PaymentConfirmed(
        Long paymentId,
        Instant approvedAt,     // 결제 승인 시각. 정산이 어느 달 매출인지 정한다
        List<Item> items
) {

    public PaymentConfirmed {
        if (paymentId == null || approvedAt == null || items == null)
            throw new IllegalArgumentException("결제, 승인 시각, 회차 목록은 비울 수 없음");
        items = List.copyOf(items);
        if (items.isEmpty())
            throw new IllegalArgumentException("결제된 회차가 없음: " + paymentId);
        if (items.stream().map(Item::orderItemId).distinct().count() != items.size())
            throw new IllegalArgumentException("같은 주문 항목이 두 번 들어 있음: " + paymentId);
    }

    // 결제된 회차 하나. 정산이 이것마다 창작자 몫을 계산한다
    public record Item(
            Long orderItemId,
            Long creatorId,
            BigDecimal price    // 회차 가격 전액. 포인트로 낸 금액도 들어간다
    ) {

        public Item {
            if (orderItemId == null || creatorId == null || price == null)
                throw new IllegalArgumentException("주문 항목, 창작자, 가격은 비울 수 없음");
            price = Amounts.normalize(price, "회차 가격");
            if (price.signum() <= 0)
                throw new IllegalArgumentException("회차 가격은 0보다 커야 함: " + price);
        }
    }
}
