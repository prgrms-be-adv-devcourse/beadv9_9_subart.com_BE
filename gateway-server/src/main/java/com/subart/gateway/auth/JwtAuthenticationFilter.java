package com.subart.gateway.auth;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Optional;

// 요청한 회원을 서비스에 알린다(#184). 서비스는 JWT를 보지 않고 이 필터가 채운 memberId만 본다.
//
// | 요청                         | 하는 일                                     |
// | Authorization 없음           | memberId 없이 넘긴다. 401은 서비스가 답한다 |
// | 서명이 맞고 만료되지 않은 JWT | memberId에 sub를 넣어 넘긴다               |
// | 그 밖의 Authorization        | 401 TOKEN_INVALID. 서비스로 보내지 않는다    |
// | /admin/**                    | role이 ADMIN이 아니면 403 ADMIN_REQUIRED     |
//
// 밖에서 보낸 memberId는 어느 경우든 먼저 지운다. 지우는 일과 채우는 일은 같이 있어야 한다.
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {
    static final String MEMBER_ID = "memberId";
    static final String ROLE = "role";
    static final String ADMIN = "ADMIN";
    private static final String BEARER = "Bearer ";

    private final ReactiveJwtDecoder decoder;   // 공개키가 없으면 null. 모든 토큰을 거절한다.

    public JwtAuthenticationFilter(ReactiveJwtDecoder decoder) {
        this.decoder = decoder;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        boolean adminPath = isAdminPath(request.getPath().pathWithinApplication().value());
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authorization == null) {
            if (adminPath) {
                return ProblemResponses.write(exchange, HttpStatus.UNAUTHORIZED, "LOGIN_REQUIRED", "로그인이 필요합니다.");
            }
            return chain.filter(withMemberId(exchange, null));
        }
        if (decoder == null || !authorization.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            return tokenInvalid(exchange);
        }
        String token = authorization.substring(BEARER.length()).trim();
        return Mono.defer(() -> decoder.decode(token))
            .map(Optional::of)
            .onErrorResume(JwtException.class, ex -> Mono.just(Optional.empty()))
            .flatMap(jwt -> jwt.isPresent()
                ? forward(exchange, chain, jwt.get(), adminPath)
                : tokenInvalid(exchange));
    }

    private Mono<Void> forward(ServerWebExchange exchange, GatewayFilterChain chain, Jwt jwt, boolean adminPath) {
        Long memberId = parseMemberId(jwt.getSubject());
        if (memberId == null) {
            return tokenInvalid(exchange);
        }
        if (adminPath && !ADMIN.equals(jwt.getClaimAsString(ROLE))) {
            return ProblemResponses.write(exchange, HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "관리자만 할 수 있습니다.");
        }
        return chain.filter(withMemberId(exchange, memberId));
    }

    private static ServerWebExchange withMemberId(ServerWebExchange exchange, Long memberId) {
        return exchange.mutate().request(request -> request.headers(headers -> {
            headers.remove(MEMBER_ID);
            if (memberId != null) {
                headers.set(MEMBER_ID, memberId.toString());
            }
        })).build();
    }

    private static Mono<Void> tokenInvalid(ServerWebExchange exchange) {
        return ProblemResponses.write(exchange, HttpStatus.UNAUTHORIZED, "TOKEN_INVALID",
            "로그인 토큰이 올바르지 않거나 만료되었습니다.");
    }

    private static boolean isAdminPath(String path) {
        return path.equals("/admin") || path.startsWith("/admin/");
    }

    private static Long parseMemberId(String subject) {
        if (subject == null) {
            return null;
        }
        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
