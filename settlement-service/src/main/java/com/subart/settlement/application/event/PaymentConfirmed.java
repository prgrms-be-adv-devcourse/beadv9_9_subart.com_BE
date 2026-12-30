package com.subart.settlement.application.event;

import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.domain.RevenueSourceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

// 회차 결제가 확정됐다고 주문이 알리는 이벤트의 본문. 결제 하나에 하나가 온다.
// 형식은 주문의 PaymentConfirmed와 맞춘다(#161). 한쪽만 바꾸면 안 된다
public record PaymentConfirmed(
    Long paymentId,
    Instant approvedAt,     // 결제 승인 시각. 매출 인식 시각으로 쓴다
    List<Item> items
) {

    // 회차마다 배분 요청 하나로 바꾼다.
    // 매출 유형은 이벤트에 없어서 RENTAL_SALE로 채운다. 매출 종류가 늘어나면 주문에 항목 추가를 요청한다
    public List<CreateAllocationCommand> toCommands() {
        List<CreateAllocationCommand> commands = new ArrayList<>();
        for (Item item : items) {
            commands.add(new CreateAllocationCommand(
                item.orderItemId(), item.creatorId(), RevenueSourceType.RENTAL_SALE, item.price(), approvedAt));
        }
        return commands;
    }

    // 결제된 회차 하나
    public record Item(
        Long orderItemId,
        Long creatorId,
        BigDecimal price    // 회차 가격 전액. 배분 기준액으로 쓴다
    ) {
    }
}
