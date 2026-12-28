/**
 * 결제가 주문에 결과를 알리는 내부 이벤트(Spring Event). outbox_event로 나가는 외부 이벤트와 다르다.
 *
 * <p>결제 상태를 바꾸는 트랜잭션 안에서 발행한다. 주문 리스너가 같은 트랜잭션에 참여하므로,
 * 리스너의 예외를 잡지 않아야 결제와 주문이 함께 롤백된다.
 */
package com.subart.payment.application.event;
