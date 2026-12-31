package com.subart.order.infrastructure.event;

import com.subart.order.application.event.OutboxRelay;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

// 앞의 차례가 끝나고 1초 뒤에 다시 보낸다. Kafka가 필요 없는 테스트에서는 끈다(order.outbox-relay.enabled=false)
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnBooleanProperty(name = "order.outbox-relay.enabled", matchIfMissing = true)
@RequiredArgsConstructor
class OutboxRelayScheduler {

    private final OutboxRelay relay;

    @Scheduled(fixedDelay = 1000)
    void run() {
        relay.relay();
    }
}
