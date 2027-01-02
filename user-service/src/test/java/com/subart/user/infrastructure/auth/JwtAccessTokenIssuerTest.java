package com.subart.user.infrastructure.auth;

import com.subart.common.error.BusinessException;
import com.subart.user.application.auth.IssuedToken;
import com.subart.user.application.auth.TokenRole;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtAccessTokenIssuerTest {
    private static final KeyPair KEYS = rsa();
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @Test
    void issuesRs256TokenWithOnlyAgreedClaims() {
        IssuedToken issued = issuer(pem(KEYS)).issue(42L, TokenRole.ADMIN);

        Jwt jwt = decode(issued.value(), KEYS);
        assertEquals("RS256", String.valueOf(jwt.getHeaders().get("alg")));
        assertEquals(Set.of("sub", "role", "iat", "exp"), jwt.getClaims().keySet());
        assertEquals("42", jwt.getSubject());
        assertEquals("ADMIN", jwt.getClaimAsString("role"));
        assertEquals(now, jwt.getIssuedAt());
        assertEquals(now.plus(Duration.ofMinutes(15)), jwt.getExpiresAt());
        assertEquals(jwt.getExpiresAt(), issued.expiresAt());
    }

    @Test
    void readsKeyWrittenOnOneLineWithEscapedNewlines() {
        String oneLine = pem(KEYS).replace("\n", "\\n");
        IssuedToken issued = issuer(oneLine).issue(43L, TokenRole.USER);
        assertEquals("USER", decode(issued.value(), KEYS).getClaimAsString("role"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        IssuedToken issued = issuer(pem(KEYS)).issue(42L, TokenRole.USER);
        assertThrows(JwtException.class, () -> decode(issued.value(), rsa()));
    }

    @Test
    void missingKeyAnswersUnavailable() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> issuer(" ").issue(42L, TokenRole.USER));
        assertEquals("TOKEN_SIGNING_UNAVAILABLE", ex.getErrorCode().code());
    }

    private JwtAccessTokenIssuer issuer(String pem) {
        return new JwtAccessTokenIssuer(pem, Duration.ofMinutes(15), clock);
    }

    private static Jwt decode(String token, KeyPair keys) {
        return NimbusJwtDecoder.withPublicKey((RSAPublicKey) keys.getPublic()).build().decode(token);
    }

    // openssl genpkey가 만드는 것과 같은 PKCS#8 PEM
    static String pem(KeyPair keys) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
            .encodeToString(keys.getPrivate().getEncoded());
        return "-----BEGIN PRIVATE KEY-----\n" + body + "\n-----END PRIVATE KEY-----\n";
    }

    static KeyPair rsa() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
