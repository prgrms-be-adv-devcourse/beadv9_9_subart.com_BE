package com.subart.gateway.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

// publicKey: user-service가 서명한 RSA 개인키의 공개키(X.509 PEM). JWT_PUBLIC_KEY 환경 변수로 넣는다.
// 줄바꿈을 \n 두 글자로 적어도 읽는다.
@ConfigurationProperties("subart.jwt")
public record GatewayJwtProperties(String publicKey) {
}
