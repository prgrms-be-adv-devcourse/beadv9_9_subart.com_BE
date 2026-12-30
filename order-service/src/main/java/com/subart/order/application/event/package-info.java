/**
 * 주문이 다른 서비스에 보내는 외부 이벤트의 본문. outbox_event를 거쳐 나간다.
 *
 * <p>결제가 주문에 알리는 내부 이벤트(com.subart.payment.application.event)와 다르다.
 * 받는 서비스가 JSON의 필드 이름을 그대로 읽으므로, 바꾸기 전에 받는 쪽과 맞춘다.
 */
package com.subart.order.application.event;
