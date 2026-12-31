/**
 * 주문이 다른 서비스에 보내는 외부 이벤트의 기록. outbox_event를 거쳐 나간다.
 *
 * <p>토픽과 본문은 common의 com.subart.common.event에 있다.
 * 결제가 주문에 알리는 내부 이벤트(com.subart.payment.application.event)와 다르다.
 */
package com.subart.order.application.event;
