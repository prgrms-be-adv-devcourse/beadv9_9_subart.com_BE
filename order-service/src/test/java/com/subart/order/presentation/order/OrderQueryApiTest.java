package com.subart.order.presentation.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 주문 조회를 컨트롤러에서 실제 PostgreSQL까지 이어서 본다. Docker가 떠 있어야 한다.
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class OrderQueryApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final UUID memberId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.update("""
                INSERT INTO orders (id, member_id, order_no, total_amount, status, created_at)
                VALUES (?, ?, '20261228-7K3M9QXT', 1400, 'PAID', '2026-12-28T07:00:00Z')
                """, orderId, memberId);
        insertItem("00000000-0000-7000-8000-000000000002", "PAID");
        insertItem("00000000-0000-7000-8000-000000000003", "REFUNDED");
    }

    @Test
    @DisplayName("주문과 항목을 돌려준다. 환불한 항목도 상태와 끝나는 시각이 보인다")
    void returnsOrder() throws Exception {
        find(memberId, orderId).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.orderNo").value("20261228-7K3M9QXT"))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.totalAmount").value(1400.0))
                .andExpect(jsonPath("$.createdAt").value("2026-12-28T07:00:00Z"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].status").value("PAID"))
                .andExpect(jsonPath("$.items[0].rentalEndsAt").value("2026-12-31T07:05:00Z"))
                .andExpect(jsonPath("$.items[1].status").value("REFUNDED"))
                .andExpect(jsonPath("$.items[1].rentalEndsAt").value("2026-12-31T07:05:00Z"));
    }

    @Test
    @DisplayName("D1. 남의 주문과 없는 주문은 똑같이 404 ORDER_NOT_FOUND다")
    void hidesOthersOrder() throws Exception {
        find(UUID.randomUUID(), orderId).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
        find(memberId, UUID.randomUUID()).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));
    }

    private ResultActions find(UUID member, UUID order) throws Exception {
        return mockMvc.perform(get("/orders/{orderId}", order).header("memberId", member));
    }

    private void insertItem(String unitId, String status) {
        jdbcTemplate.update("""
                INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
                VALUES (?, ?, ?, ?::uuid, ?, 700, 259200, ?, '2026-12-31T07:05:00Z')
                """, UUID.randomUUID(), orderId, memberId, unitId, UUID.randomUUID(), status);
    }
}
