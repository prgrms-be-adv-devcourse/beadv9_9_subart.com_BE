package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.order.TestIds;
import com.subart.order.application.cart.CartService;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.cart.CartItem;
import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.event.PaymentConfirmedEvent;
import com.subart.payment.application.event.PaymentFailedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

// 결제가 발행한 이벤트가 주문에 반영되는지 실제 PostgreSQL로 본다. B로 시작하는 번호는 spec.md 10장의 인수 조건이다.
// 결제 패키지가 아직 없어 테스트가 이벤트를 발행한다. 커밋과 롤백을 봐야 해서 테스트를 트랜잭션으로 묶지 않는다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PaymentResultListenerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final Instant approvedAt = Instant.now().minusSeconds(60);
    private final Long memberId = TestIds.next();
    private final Long unit2 = TestIds.next();
    private final Long unit3 = TestIds.next();

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private UnitReader unitReader;

    @MockitoBean
    private PaymentFacade payments;

    @BeforeEach
    void setUp() {
        given(unitReader.findAll(any())).willAnswer(call -> call.<Collection<Long>>getArgument(0).stream()
                .map(id -> new UnitSnapshot(id, TestIds.next(), new BigDecimal("700"), 259_200, true))
                .toList());
    }

    @Test
    @DisplayName("B1. 확정되면 주문과 항목이 PAID가 되고, 항목마다 이용권이 생기고, 산 회차만 장바구니에서 빠진다")
    void appliesConfirmedPayment() {
        Long notOrdered = TestIds.next();
        List.of(unit2, unit3, notOrdered).forEach(unit -> cartService.add(memberId, unit));
        Long otherMember = TestIds.next();
        cartService.add(otherMember, unit2);
        Long orderId = order(unit2, unit3);

        publish(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt));

        assertThat(orderStatus(orderId)).isEqualTo("PAID");
        assertThat(itemStatuses(orderId)).containsExactly("PAID", "PAID");
        assertThat(count("""
                SELECT count(*) FROM rental_entitlement e JOIN order_item i ON i.id = e.order_item_id
                WHERE i.order_id = ? AND e.ends_at = i.ends_at AND e.ends_at = e.starts_at + interval '72 hours'
                """, orderId)).isEqualTo(2);
        assertThat(cartService.getItems(memberId)).extracting(CartItem::getUnitId).containsExactly(notOrdered);
        assertThat(cartService.getItems(otherMember)).hasSize(1);
    }

    @Test
    @DisplayName("B2. 확정을 두 번 받아도 끝나는 시각과 이용권이 그대로고, 그 뒤에 담은 것을 지우지 않는다")
    void ignoresRepeatedConfirmation() {
        Long orderId = order(unit2);
        publish(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt));
        cartService.add(memberId, unit2);

        publish(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt.plusSeconds(10)));

        assertThat(count("""
                SELECT count(*) FROM rental_entitlement e JOIN order_item i ON i.id = e.order_item_id
                WHERE i.order_id = ? AND e.ends_at = i.ends_at AND e.ends_at = e.starts_at + interval '72 hours'
                """, orderId)).isEqualTo(1);
        assertThat(cartService.getItems(memberId)).hasSize(1);
    }

    @Test
    @DisplayName("B3. 실패하면 주문은 FAILED, 항목은 CANCELED다. 장바구니는 그대로고 같은 회차를 다시 주문할 수 있다")
    void appliesFailedPayment() {
        cartService.add(memberId, unit2);
        Long orderId = order(unit2);
        PaymentFailedEvent failed = new PaymentFailedEvent(UUID.randomUUID(), orderId);

        publish(failed);
        publish(failed);

        assertThat(orderStatus(orderId)).isEqualTo("FAILED");
        assertThat(itemStatuses(orderId)).containsExactly("CANCELED");
        assertThat(cartService.getItems(memberId)).hasSize(1);
        assertThat(order(unit2)).isNotEqualTo(orderId);
    }

    @Test
    @DisplayName("B4. 실패한 주문에 확정이 오면 예외가 나고 결제 쪽 변경까지 롤백된다")
    void rejectsConfirmationOfFailedOrder() {
        Long orderId = order(unit2);
        publish(new PaymentFailedEvent(UUID.randomUUID(), orderId));

        assertRejectedWithCaller(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt));

        assertThat(orderStatus(orderId)).isEqualTo("FAILED");
        assertThat(count("SELECT count(*) FROM rental_entitlement WHERE member_id = ?", memberId)).isZero();
    }

    @Test
    @DisplayName("확정된 주문에 실패가 오거나 주문이 없으면 예외가 난다")
    void rejectsMismatchedEvents() {
        Long orderId = order(unit2);
        publish(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt));

        assertRejectedWithCaller(new PaymentFailedEvent(UUID.randomUUID(), orderId));
        assertRejectedWithCaller(new PaymentConfirmedEvent(UUID.randomUUID(), TestIds.next(), approvedAt));

        assertThat(orderStatus(orderId)).isEqualTo("PAID");
    }

    @Test
    @DisplayName("B5. 확정이 커밋되기 직전에 같은 회차가 든 주문을 하면 거절되고 결제 대기 항목이 남지 않는다. 다시 주문하면 대여 중이라 거절된다")
    void rejectsOrderDuringConfirmation() throws Exception {
        Long orderId = order(unit2);
        CountDownLatch ordering = new CountDownLatch(1);
        CountDownLatch confirmed = new CountDownLatch(1);
        // 주문이 옛 상태를 읽고 결제에 물으면, 확정이 커밋된 뒤에 READY가 아니라고 답한다
        given(payments.failIfReady(orderId)).willAnswer(call -> {
            ordering.countDown();
            assertThat(confirmed.await(10, TimeUnit.SECONDS)).isTrue();
            return false;
        });

        CompletableFuture<Long> second = transaction.execute(status -> {
            events.publishEvent(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt));
            CompletableFuture<Long> running = CompletableFuture.supplyAsync(() -> order(unit2, unit3));
            await(ordering);
            return running;
        });
        confirmed.countDown();

        assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS)).cause()
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.ORDER_PAYMENT_IN_PROGRESS));
        assertThat(count("SELECT count(*) FROM order_item WHERE member_id = ? AND status = 'PENDING'", memberId)).isZero();
        assertThatThrownBy(() -> order(unit2, unit3)).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.UNIT_ALREADY_RENTED));
    }

    @Test
    @DisplayName("B6. 트랜잭션 밖에서 발행하면 예외가 나고 주문이 바뀌지 않는다")
    void requiresTransaction() {
        Long orderId = order(unit2);

        assertThatThrownBy(() -> events.publishEvent(new PaymentConfirmedEvent(UUID.randomUUID(), orderId, approvedAt)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> events.publishEvent(new PaymentFailedEvent(UUID.randomUUID(), orderId)))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThat(orderStatus(orderId)).isEqualTo("PENDING");
    }

    private Long order(Long... unitIds) {
        return orderService.create(memberId, List.of(unitIds)).order().getId();
    }

    private void publish(Object event) {
        transaction.executeWithoutResult(status -> events.publishEvent(event));
    }

    // 발행한 쪽이 같은 트랜잭션에서 바꾼 것도 남지 않아야 한다. 결제 테이블이 없어 장바구니 행으로 대신 본다
    private void assertRejectedWithCaller(Object event) {
        Long marker = TestIds.next();
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            cartService.add(marker, unit2);
            events.publishEvent(event);
        })).isInstanceOf(IllegalStateException.class);
        assertThat(cartService.getItems(marker)).isEmpty();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private String orderStatus(Long orderId) {
        return jdbcTemplate.queryForObject("SELECT status FROM orders WHERE id = ?", String.class, orderId);
    }

    private List<String> itemStatuses(Long orderId) {
        return jdbcTemplate.queryForList("SELECT status FROM order_item WHERE order_id = ?", String.class, orderId);
    }

    private long count(String sql, Long id) {
        return jdbcTemplate.queryForObject(sql, Long.class, id);
    }
}
