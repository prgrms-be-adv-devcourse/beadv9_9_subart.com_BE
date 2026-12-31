package com.subart.user.infrastructure.auth;

import com.subart.user.application.auth.AccessTokenIssuer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Slf4j
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
class JwtConfig {

    @Bean
    AccessTokenIssuer accessTokenIssuer(JwtProperties properties) {
        var issuer = new JwtAccessTokenIssuer(properties.privateKey(), properties.accessTokenTtl(), Clock.systemUTC());
        if (!issuer.canIssue()) {
            log.warn("JWT_PRIVATE_KEY가 없어 로그인 토큰을 발급하지 않습니다. 발급 요청은 503으로 답합니다.");
        }
        return issuer;
    }
}
