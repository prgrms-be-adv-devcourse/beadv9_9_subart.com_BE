package com.subart.gateway.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPublicKey;

@Slf4j
@Configuration
@EnableConfigurationProperties(GatewayJwtProperties.class)
class JwtFilterConfig {

    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(GatewayJwtProperties properties) {
        String pem = properties.publicKey();
        if (pem == null || pem.isBlank()) {
            log.warn("JWT_PUBLIC_KEY가 없어 JWT를 확인할 수 없습니다. Bearer 토큰이 붙은 요청은 401로 답합니다.");
            return new JwtAuthenticationFilter(null);
        }
        return new JwtAuthenticationFilter(decoder(pem));
    }

    // 만료 시각(exp)은 기본 검증기가 확인한다. 서버 사이의 시계 차이로 60초까지는 봐준다.
    static ReactiveJwtDecoder decoder(String pem) {
        String normalized = pem.replace("\\n", "\n").trim();
        RSAPublicKey publicKey = RsaKeyConverters.x509()
            .convert(new ByteArrayInputStream(normalized.getBytes(StandardCharsets.US_ASCII)));
        return NimbusReactiveJwtDecoder.withPublicKey(publicKey)
            .signatureAlgorithm(SignatureAlgorithm.RS256)
            .build();
    }
}
