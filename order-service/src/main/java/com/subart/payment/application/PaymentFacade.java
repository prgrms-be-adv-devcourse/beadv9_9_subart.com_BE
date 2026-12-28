package com.subart.payment.application;

import java.math.BigDecimal;
import java.util.UUID;

// 주문 패키지가 결제에 일을 시킬 때 부르는 창구. 결제의 다른 클래스는 주문에서 직접 쓰지 않는다.
// 결제 결과는 반환값이 아니라 event 패키지의 이벤트로 알린다.
public interface PaymentFacade {

    // 주문의 READY 결제를 만든다. 주문 생성 트랜잭션에 참여한다.
    void prepare(UUID orderId, UUID memberId, BigDecimal amount);

    // 주문의 결제가 READY면 FAILED로 바꾸고 true를, 이미 다른 상태면 그대로 두고 false를 돌려준다.
    // 주문 생성 트랜잭션에 참여한다. 주문이 스스로 실패 처리하므로 PaymentFailedEvent를 발행하지 않는다.
    boolean failIfReady(UUID orderId);

    // 주문 항목 하나의 환불을 시작한다. amount는 항목의 가격이고, rentalEntitlementId는 열람을 멈출 때 쓴다.
    // 외부 API를 부르므로 트랜잭션 없이 호출한다. 결제가 안에서 나눠 커밋한다.
    RefundResult requestRefund(UUID orderId, UUID orderItemId, UUID rentalEntitlementId, UUID memberId, BigDecimal amount);
}
