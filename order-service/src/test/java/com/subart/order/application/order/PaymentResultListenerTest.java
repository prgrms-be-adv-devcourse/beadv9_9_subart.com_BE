package com.subart.order.application.order;

import com.subart.common.error.BusinessException;
import com.subart.common.event.EntitlementGranted;
import com.subart.common.event.PaymentConfirmed;
import com.subart.order.TestIds;
import com.subart.order.application.cart.CartService;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.cart.CartItem;
import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.event.PaymentConfirmedEvent;
import com.subart.payment.application.event.PaymentFailedEvent;
import org.assertj.core.api.AbstractThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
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

    @Autowired
    private JsonMapper jsonMapper;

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

        publish(new PaymentConfirmedEvent(TestIds.next(), orderId, approvedAt));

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
    @DisplayName("B1. 확정되면 정산에 보낼 이벤트 하나와 이용권마다 content-service에 보낼 이벤트 하나가 저장된다")
    void recordsEventsOfConfirmedPayment() {
        Long orderId = order(unit2, unit3);
        Long paymentId = TestIds.next();
        Instant approved = approvedAt.truncatedTo(ChronoUnit.MICROS);       // DB의 정밀도에 맞춘다

        publish(new PaymentConfirmedEvent(paymentId, orderId, approved));

        List<PaymentConfirmed> confirmed = payloads(PaymentConfirmed.class, """
                SELECT payload FROM outbox_event
                WHERE event_type = 'PAYMENT_CONFIRMED' AND aggregate_type = 'PAYMENT' AND aggregate_id = ? AND aggregate_seq = 1
                  AND message_key = aggregate_id AND published_at IS NULL
                """, paymentId);
        List<PaymentConfirmed.Item> items = jdbcTemplate.query("SELECT id, creator_id, price FROM order_item WHERE order_id = ? ORDER BY id",
                (row, n) -> new PaymentConfirmed.Item(row.getLong("id"), row.getLong("creator_id"), row.getBigDecimal("price")), orderId);
        assertThat(confirmed).singleElement().satisfies(payload -> {
            assertThat(payload.paymentId()).isEqualTo(paymentId);
            assertThat(payload.approvedAt()).isEqualTo(approved);
            assertThat(payload.items()).containsExactlyInAnyOrderElementsOf(items).hasSize(2)
                    .allSatisfy(item -> assertThat(item.price()).isEqualByComparingTo("700"));
        });

        List<EntitlementGranted> granted = payloads(EntitlementGranted.class, """
                SELECT o.payload FROM outbox_event o JOIN rental_entitlement e ON e.id = o.aggregate_id
                WHERE o.event_type = 'ENTITLEMENT_GRANTED' AND o.aggregate_type = 'RENTAL_ENTITLEMENT' AND o.aggregate_seq = e.event_sequence
                  AND o.message_key = e.id AND e.member_id = ?
                """, memberId);
        List<EntitlementGranted> entitlements = jdbcTemplate.query("SELECT * FROM rental_entitlement WHERE member_id = ?",
                (row, n) -> new EntitlementGranted(row.getLong("id"), row.getLong("member_id"), row.getLong("unit_id"),
                        row.getTimestamp("starts_at").toInstant(), row.getTimestamp("ends_at").toInstant()), memberId);
        assertThat(granted).hasSize(2).containsExactlyInAnyOrderElementsOf(entitlements);
    }

    @Test
    @DisplayName("이벤트를 저장하지 못하면 주문, 이용권, 장바구니와 결제 쪽 변경까지 모두 롤백된다")
    void rollsBackWhenEventIsNotRecorded() {
        cartService.add(memberId, unit2);
        Long orderId = order(unit2);
        Long paymentId = TestIds.next();
        // 같은 결제의 1번 이벤트를 먼저 넣어 유니크(uq_outbox_event_aggregate_seq)에 걸리게 한다
        jdbcTemplate.update("""
                INSERT INTO outbox_event (event_id, event_type, aggregate_type, aggregate_id, aggregate_seq, message_key, payload, occurred_at, attempt_count, created_at)
                VALUES (gen_random_uuid(), 'PAYMENT_CONFIRMED', 'PAYMENT', ?, 1, 1, '{}', now(), 0, now())
                """, paymentId);
        Long marker = TestIds.next();

        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            cartService.add(marker, unit2);
            events.publishEvent(new PaymentConfirmedEvent(paymentId, orderId, approvedAt));
        })).isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("uq_outbox_event_aggregate_seq");

        assertThat(cartService.getItems(marker)).isEmpty();
        assertThat(orderStatus(orderId)).isEqualTo("PENDING");
        assertThat(count("SELECT count(*) FROM rental_entitlement WHERE member_id = ?", memberId)).isZero();
        assertThat(entitlementEvents()).isZero();
        assertThat(cartService.getItems(memberId)).hasSize(1);
    }

    @Test
    @DisplayName("B2. 확정을 두 번 받아도 끝나는 시각, 이용권, 저장된 이벤트가 그대로고, 그 뒤에 담은 것을 지우지 않는다")
    void ignoresRepeatedConfirmation() {
        Long orderId = order(unit2);
        Long paymentId = TestIds.next();
        publish(new PaymentConfirmedEvent(paymentId, orderId, approvedAt));
        cartService.add(memberId, unit2);

        publish(new PaymentConfirmedEvent(paymentId, orderId, approvedAt.plusSeconds(10)));

        assertThat(count("""
                SELECT count(*) FROM rental_entitlement e JOIN order_item i ON i.id = e.order_item_id
                WHERE i.order_id = ? AND e.ends_at = i.ends_at AND e.ends_at = e.starts_at + interval '72 hours'
                """, orderId)).isEqualTo(1);
        assertThat(paymentEvents(paymentId)).isEqualTo(1);
        assertThat(entitlementEvents()).isEqualTo(1);
        assertThat(cartService.getItems(memberId)).hasSize(1);
    }

    @Test
    @DisplayName("B3. 실패하면 주문은 FAILED, 항목은 CANCELED다. 장바구니는 그대로고 같은 회차를 다시 주문할 수 있다")
    void appliesFailedPayment() {
        cartService.add(memberId, unit2);
        Long orderId = order(unit2);
        PaymentFailedEvent failed = new PaymentFailedEvent(TestIds.next(), orderId);

        publish(failed);
        publish(failed);

        assertThat(orderStatus(orderId)).isEqualTo("FAILED");
        assertThat(itemStatuses(orderId)).containsExactly("CANCELED");
        assertThat(cartService.getItems(memberId)).hasSize(1);
        assertThat(order(unit2)).isNotEqualTo(orderId);
    }

    @Test
    @DisplayName("B4. 실패한 주문에 확정이 오면 ORDER_STATUS_CONFLICT가 나고 결제 쪽 변경까지 롤백된다. 이벤트도 저장되지 않는다")
    void rejectsConfirmationOfFailedOrder() {
        Long orderId = order(unit2);
        Long paymentId = TestIds.next();
        publish(new PaymentFailedEvent(paymentId, orderId));

        assertRejectedWithCaller(new PaymentConfirmedEvent(paymentId, orderId, approvedAt)).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.ORDER_STATUS_CONFLICT));

        assertThat(orderStatus(orderId)).isEqualTo("FAILED");
        assertThat(paymentEvents(paymentId)).isZero();
        assertThat(entitlementEvents()).isZero();
        assertThat(count("SELECT count(*) FROM rental_entitlement WHERE member_id = ?", memberId)).isZero();
    }

    @Test
    @DisplayName("확정된 주문에 실패가 오면 ORDER_STATUS_CONFLICT가 나고, 주문이 없으면 IllegalStateException이 난다. 둘 다 결제 쪽 변경까지 롤백된다")
    void rejectsMismatchedEvents() {
        Long orderId = order(unit2);
        publish(new PaymentConfirmedEvent(TestIds.next(), orderId, approvedAt));

        assertRejectedWithCaller(new PaymentFailedEvent(TestIds.next(), orderId)).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.ORDER_STATUS_CONFLICT));
        assertRejectedWithCaller(new PaymentConfirmedEvent(TestIds.next(), TestIds.next(), approvedAt))
                .isInstanceOf(IllegalStateException.class);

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
            events.publishEvent(new PaymentConfirmedEvent(TestIds.next(), orderId, approvedAt));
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

        assertThatThrownBy(() -> events.publishEvent(new PaymentConfirmedEvent(TestIds.next(), orderId, approvedAt)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> events.publishEvent(new PaymentFailedEvent(TestIds.next(), orderId)))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThat(orderStatus(orderId)).isEqualTo("PENDING");
    }

    private Long order(Long... unitIds) {
        return orderService.create(memberId, List.of(unitIds)).order().getId();
    }

    private void publish(Object event) {
        transaction.executeWithoutResult(status -> events.publishEvent(event));
    }

    // 발행한 쪽이 같은 트랜잭션에서 바꾼 것도 남지 않아야 한다. 결제 테이블이 없어 장바구니 행으로 대신 본다.
    // 예외의 종류는 부르는 쪽이 확인한다
    private AbstractThrowableAssert<?, ? extends Throwable> assertRejectedWithCaller(Object event) {
        Long marker = TestIds.next();
        var thrown = assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            cartService.add(marker, unit2);
            events.publishEvent(event);
        }));
        assertThat(cartService.getItems(marker)).isEmpty();
        return thrown;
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

    private long paymentEvents(Long paymentId) {
        return count("SELECT count(*) FROM outbox_event WHERE aggregate_type = 'PAYMENT' AND aggregate_id = ?", paymentId);
    }

    // 이용권이 롤백돼도 셀 수 있게 이벤트의 본문에서 회원을 찾는다
    private long entitlementEvents() {
        return count("SELECT count(*) FROM outbox_event WHERE event_type = 'ENTITLEMENT_GRANTED' AND (payload ->> 'memberId')::bigint = ?", memberId);
    }

    private <T> List<T> payloads(Class<T> type, String sql, Long id) {
        return jdbcTemplate.queryForList(sql, String.class, id).stream().map(json -> jsonMapper.readValue(json, type)).toList();
    }

    private long count(String sql, Long id) {
        return jdbcTemplate.queryForObject(sql, Long.class, id);
    }
}
