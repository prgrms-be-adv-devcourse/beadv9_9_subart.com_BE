package com.subart.content.common.presentation;

import com.subart.content.common.application.CorrelationIds;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();
    private final List<UUID> seen = new ArrayList<>();

    @Test
    @DisplayName("한 요청 안에서는 번호가 같고, 요청이 다르면 번호도 다르다")
    void keepsOneNumberPerRequest() throws Exception {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) -> {
            seen.add(CorrelationIds.current());
            seen.add(CorrelationIds.current());
        });
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) ->
            seen.add(CorrelationIds.current()));

        assertEquals(seen.get(0), seen.get(1));
        assertNotEquals(seen.get(0), seen.get(2));
    }

    @Test
    @DisplayName("요청을 처리하다 오류가 나도 번호를 지운다")
    void clearsNumberAfterFailure() {
        assertThrows(IllegalStateException.class, () ->
            filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (request, response) -> {
                throw new IllegalStateException("처리 실패");
            }));

        assertNull(MDC.get(CorrelationIds.MDC_KEY));
    }
}
