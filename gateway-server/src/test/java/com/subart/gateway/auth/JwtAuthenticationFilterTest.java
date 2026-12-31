package com.subart.gateway.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {
    private static final KeyPair KEYS = rsa();
    private static final KeyPair OTHER_KEYS = rsa();

    private final JwtAuthenticationFilter filter =
        new JwtAuthenticationFilter(JwtFilterConfig.decoder(publicPem(KEYS)));
    private final AtomicReference<MockServerWebExchangeView> forwarded = new AtomicReference<>();

    @Test
    void validTokenReplacesForgedMemberId() {
        var exchange = exchange(request("/me/orders").header("memberId", "42")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "43", "USER", 900)));

        run(exchange);

        assertThat(forwardedMemberId()).isEqualTo("43");
    }

    @Test
    void requestWithoutTokenGoesOnWithoutMemberId() {
        var exchange = exchange(request("/series/1").header("memberId", "42"));

        run(exchange);

        assertThat(forwarded.get()).isNotNull();
        assertThat(forwardedMemberId()).isNull();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        expectProblem(request("/me/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(OTHER_KEYS, "43", "USER", 900)),
            HttpStatus.UNAUTHORIZED, "TOKEN_INVALID");
    }

    @Test
    void expiredTokenIsRejected() {
        // 시계 차이로 60초까지는 봐주므로 그보다 오래 지난 토큰을 쓴다.
        expectProblem(request("/me/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "43", "USER", -120)),
            HttpStatus.UNAUTHORIZED, "TOKEN_INVALID");
    }

    @Test
    void malformedAuthorizationIsRejected() {
        expectProblem(request("/me/orders").header(HttpHeaders.AUTHORIZATION, "Basic abc"),
            HttpStatus.UNAUTHORIZED, "TOKEN_INVALID");
        expectProblem(request("/me/orders").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"),
            HttpStatus.UNAUTHORIZED, "TOKEN_INVALID");
        expectProblem(request("/me/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "abc", "USER", 900)),
            HttpStatus.UNAUTHORIZED, "TOKEN_INVALID");
    }

    @Test
    void adminPathNeedsAdminRole() {
        expectProblem(request("/admin/users/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "43", "USER", 900)),
            HttpStatus.FORBIDDEN, "ADMIN_REQUIRED");
        expectProblem(request("/admin/users/1"), HttpStatus.UNAUTHORIZED, "LOGIN_REQUIRED");

        var exchange = exchange(request("/admin/users/1")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "1", "ADMIN", 900)));
        run(exchange);
        assertThat(forwardedMemberId()).isEqualTo("1");
    }

    @Test
    void withoutPublicKeyEveryTokenIsRejectedButAnonymousRequestsPass() {
        var noKey = new JwtAuthenticationFilter(null);
        var withToken = exchange(request("/me/orders")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(KEYS, "43", "USER", 900)));
        noKey.filter(withToken, capture()).block();
        assertThat(withToken.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwarded.get()).isNull();

        noKey.filter(exchange(request("/series/1").header("memberId", "42")), capture()).block();
        assertThat(forwardedMemberId()).isNull();
    }

    @Test
    void problemBodyHasTheSameShapeAsServices() {
        var exchange = exchange(request("/me/orders").header(HttpHeaders.AUTHORIZATION, "Basic abc"));
        run(exchange);
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(exchange.getResponse().getBodyAsString().block()).isEqualTo(
            "{\"status\":401,\"title\":\"Unauthorized\",\"detail\":\"로그인 토큰이 올바르지 않거나 만료되었습니다.\","
                + "\"instance\":\"/me/orders\",\"code\":\"TOKEN_INVALID\"}");
    }

    // ---

    private void expectProblem(MockServerHttpRequest.BaseBuilder<?> request, HttpStatus status, String code) {
        forwarded.set(null);
        var exchange = exchange(request);
        run(exchange);
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(status);
        assertThat(exchange.getResponse().getBodyAsString().block()).contains("\"code\":\"" + code + "\"");
        assertThat(forwarded.get()).as("서비스로 보내지 않는다").isNull();
    }

    private void run(MockServerWebExchange exchange) {
        filter.filter(exchange, capture()).block();
    }

    private GatewayFilterChain capture() {
        return exchange -> {
            forwarded.set(new MockServerWebExchangeView(exchange.getRequest().getHeaders().getFirst("memberId")));
            return Mono.empty();
        };
    }

    private String forwardedMemberId() {
        assertThat(forwarded.get()).as("서비스로 넘겼다").isNotNull();
        return forwarded.get().memberId();
    }

    private record MockServerWebExchangeView(String memberId) {
    }

    private static MockServerHttpRequest.BaseBuilder<?> request(String path) {
        return MockServerHttpRequest.get(path);
    }

    private static MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> request) {
        return MockServerWebExchange.from(request);
    }

    private static String token(KeyPair keys, String subject, String role, long expiresInSeconds) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var jwk = new RSAKey.Builder((RSAPublicKey) keys.getPublic()).privateKey((RSAPrivateKey) keys.getPrivate()).build();
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
        var claims = JwtClaimsSet.builder()
            .subject(subject)
            .claim("role", role)
            .issuedAt(now.minus(Duration.ofMinutes(20)))
            .expiresAt(now.plusSeconds(expiresInSeconds))
            .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    // openssl rsa -pubout이 만드는 것과 같은 X.509 PEM
    private static String publicPem(KeyPair keys) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
            .encodeToString(keys.getPublic().getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----\n";
    }

    private static KeyPair rsa() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
