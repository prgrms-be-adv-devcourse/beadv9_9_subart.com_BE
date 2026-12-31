package com.subart.user.infrastructure.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.subart.common.error.BusinessException;
import com.subart.user.application.auth.AccessTokenIssuer;
import com.subart.user.application.auth.IssuedToken;
import com.subart.user.application.auth.TokenRole;
import com.subart.user.common.exception.ErrorCode;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

// #184의 JWT: sub(회원 id), role(USER·ADMIN), iat, exp. 이메일·이름·전화번호는 넣지 않는다.
public class JwtAccessTokenIssuer implements AccessTokenIssuer {
    static final String ROLE = "role";

    private final JwtEncoder encoder;   // 개인키가 없으면 null. 서비스는 뜨고 발급만 503이다.
    private final Duration ttl;
    private final Clock clock;

    public JwtAccessTokenIssuer(String privateKeyPem, Duration ttl, Clock clock) {
        this.encoder = privateKeyPem == null || privateKeyPem.isBlank()
            ? null
            : new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(RsaPemKeys.signingKey(privateKeyPem))));
        this.ttl = ttl;
        this.clock = clock;
    }

    boolean canIssue() {
        return encoder != null;
    }

    @Override
    public IssuedToken issue(Long memberId, TokenRole role) {
        if (encoder == null) {
            throw new BusinessException(ErrorCode.TOKEN_SIGNING_UNAVAILABLE);
        }
        Instant issuedAt = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(ttl);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(memberId.toString())
            .claim(ROLE, role.name())
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }
}
