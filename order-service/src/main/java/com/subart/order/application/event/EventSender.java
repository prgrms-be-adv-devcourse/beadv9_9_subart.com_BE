package com.subart.order.application.event;

import com.subart.order.domain.outbox.OutboxEvent;

// 이벤트 하나를 메시지 브로커로 보낸다. 구현은 infrastructure에 있다
public interface EventSender {

    // 브로커가 받았다고 답할 때까지 기다린다.
    // 이벤트 자체의 문제면 UnsendableEventException을 던진다. 그 밖의 예외는 원인을 몰라도 잠시 뒤 다시 보낼 수 있는 것으로 본다
    void send(OutboxEvent event);
}
