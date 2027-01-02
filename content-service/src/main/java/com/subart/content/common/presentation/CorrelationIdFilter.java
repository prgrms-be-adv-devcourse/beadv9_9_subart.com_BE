package com.subart.content.common.presentation;

import com.subart.content.common.application.CorrelationIds;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

// 요청마다 새 요청 번호를 만든다. 다른 필터의 로그에도 번호가 남게 가장 먼저 돈다.
// 밖에서 보낸 번호는 받지 않는다. 서비스끼리 번호를 이어받는 것은 팀이 헤더를 정한 뒤에 넣는다.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        MDC.put(CorrelationIds.MDC_KEY, UUID.randomUUID().toString());
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(CorrelationIds.MDC_KEY);     // 스레드를 다음 요청이 다시 쓰므로 반드시 지운다
        }
    }
}
