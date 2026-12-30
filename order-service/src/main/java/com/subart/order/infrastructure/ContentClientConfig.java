package com.subart.order.infrastructure;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.ImportHttpServices;

// 주소와 시간 제한은 config-repo/order-service.yml의 spring.http.serviceclient.content-service에 있다.
@Configuration
@ImportHttpServices(group = "content-service", types = ContentUnitClient.class)
class ContentClientConfig {
}
