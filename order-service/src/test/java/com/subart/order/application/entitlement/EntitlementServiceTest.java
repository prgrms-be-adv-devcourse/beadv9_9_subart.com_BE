package com.subart.order.application.entitlement;

import com.subart.order.domain.order.OrderItem;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 이용권을 실제 DB에 저장해 확인한다. Docker가 떠 있어야 한다.
// 트랜잭션이 취소되는 경우도 봐야 해서 테스트를 되돌리지 않는다. 대신 테스트마다 새 주문을 쓴다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class EntitlementServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final Instant paidAt = Instant.parse("2026-12-28T08:00:00Z");
    private final UUID orderId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID threeDayItemId = UUID.randomUUID();
    private final UUID oneDayItemId = UUID.randomUUID();

    @Autowired
    private EntitlementService entitlementService;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 결제가 확정된 주문 하나. 72시간 대여와 24시간 대여가 들어 있다.
    @BeforeEach
    void insertPaidOrder() {
        jdbcTemplate.update("""
                INSERT INTO orders (id, member_id, order_no, total_amount, status, created_at)
                VALUES (?, ?, ?, 1000, 'PAID', '2026-12-28T07:59:00Z')
                """, orderId, memberId, orderId.toString());
        jdbcTemplate.update("""
                INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
                VALUES (?, ?, ?, ?, ?, 700, 259200, 'PAID', '2026-12-31T08:00:00Z')
                """, threeDayItemId, orderId, memberId, UUID.randomUUID(), UUID.randomUUID());
        jdbcTemplate.update("""
                INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
                VALUES (?, ?, ?, ?, ?, 300, 86400, 'PAID', '2026-12-29T08:00:00Z')
                """, oneDayItemId, orderId, memberId, UUID.randomUUID(), UUID.randomUUID());
    }

    @Test
    @DisplayName("주문 항목마다 이용권이 하나씩 생기고, 끝나는 시각이 주문 항목과 같다")
    void grantsOnePerItem() {
        transaction.executeWithoutResult(status -> entitlementService.grant(
                List.of(entityManager.find(OrderItem.class, threeDayItemId), entityManager.find(OrderItem.class, oneDayItemId)), paidAt));

        assertEquals(2, jdbcTemplate.queryForObject("""
                SELECT count(*) FROM rental_entitlement e JOIN order_item i ON i.id = e.order_item_id
                WHERE i.order_id = ? AND e.starts_at = '2026-12-28T08:00:00Z' AND e.ends_at = i.ends_at
                  AND e.member_id = i.member_id AND e.unit_id = i.unit_id
                """, Long.class, orderId));
    }

    @Test
    @DisplayName("같은 주문으로 두 번 불러도 이용권은 항목마다 하나다")
    void grantsOnlyOnce() {
        transaction.executeWithoutResult(status -> entitlementService.grant(
                List.of(entityManager.find(OrderItem.class, threeDayItemId), entityManager.find(OrderItem.class, oneDayItemId)), paidAt));
        transaction.executeWithoutResult(status -> entitlementService.grant(
                List.of(entityManager.find(OrderItem.class, threeDayItemId), entityManager.find(OrderItem.class, oneDayItemId)), paidAt));

        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT count(*) FROM rental_entitlement WHERE member_id = ?", Long.class, memberId));
    }

    @Test
    @DisplayName("트랜잭션 없이 부르면 실패한다")
    void rejectsCallWithoutTransaction() {
        List<OrderItem> items = List.of(entityManager.find(OrderItem.class, threeDayItemId));

        assertThrows(IllegalTransactionStateException.class, () -> entitlementService.grant(items, paidAt));
    }

    @Test
    @DisplayName("부른 쪽의 트랜잭션이 취소되면 이용권도 남지 않는다")
    void rollsBackWithCaller() {
        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            entitlementService.grant(List.of(entityManager.find(OrderItem.class, threeDayItemId)), paidAt);
            entityManager.flush();
            throw new IllegalStateException("이용권을 만든 뒤 결제 확정이 실패함");
        }));

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT count(*) FROM rental_entitlement WHERE member_id = ?", Long.class, memberId));
    }

    @Test
    @DisplayName("결제가 확정되지 않은 항목에는 이용권을 만들지 않는다")
    void rejectsUnpaidItem() {
        jdbcTemplate.update("UPDATE order_item SET status = 'PENDING', ends_at = NULL WHERE id = ?", threeDayItemId);

        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> entitlementService.grant(
                List.of(entityManager.find(OrderItem.class, threeDayItemId)), paidAt)));
    }

    @Test
    @DisplayName("주문 항목이 없으면 실패한다")
    void rejectsEmptyItems() {
        assertThrows(IllegalArgumentException.class,
                () -> transaction.executeWithoutResult(status -> entitlementService.grant(List.of(), paidAt)));
    }
}
