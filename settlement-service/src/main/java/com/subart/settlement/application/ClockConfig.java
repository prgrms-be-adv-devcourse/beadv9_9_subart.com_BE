package com.subart.settlement.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

// 현재 시각을 주는 Clock. 유스케이스가 Instant.now() 대신 이것을 쓰면 테스트에서 시각을 고정할 수 있다
@Configuration
class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
