package com.subart.user.infrastructure.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

// privateKey: RS256 서명용 RSA 개인키(PKCS#8 PEM). 커밋하지 않고 JWT_PRIVATE_KEY 환경 변수로 넣는다.
// 줄바꿈을 \n 두 글자로 적어도 읽는다.
@ConfigurationProperties("subart.jwt")
public record JwtProperties(String privateKey, @DefaultValue("15m") Duration accessTokenTtl) {
}
