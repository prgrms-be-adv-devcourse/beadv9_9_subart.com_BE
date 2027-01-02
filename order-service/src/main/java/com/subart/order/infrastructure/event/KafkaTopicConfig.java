package com.subart.order.infrastructure.event;

import com.subart.common.event.EventTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// 주문이 이벤트를 보내는 토픽. 없으면 KafkaEventSender가 처음 보낼 때 만든다.
// 복제본 수는 적지 않아 브로커의 기본값을 따른다. 로컬은 브로커가 한 대라 1이다
@Configuration(proxyBeanMethods = false)
class KafkaTopicConfig {

    @Bean
    NewTopic paymentTopic() {
        return TopicBuilder.name(EventTopics.PAYMENT).partitions(EventTopics.PARTITIONS).build();
    }

    @Bean
    NewTopic entitlementTopic() {
        return TopicBuilder.name(EventTopics.ENTITLEMENT).partitions(EventTopics.PARTITIONS).build();
    }
}
