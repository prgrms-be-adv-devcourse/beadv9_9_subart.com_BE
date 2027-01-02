package com.subart.order.presentation.order;

import com.subart.order.TestIds;
import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.RefundResult;
import com.subart.payment.domain.refund.RefundStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 환불 요청을 컨트롤러에서 실제 PostgreSQL까지 이어서 본다. C로 시작하는 번호는 spec.md 10장의 인수 조건이다.
// 결제는 가짜다. 열람 정지와 돈의 이동은 결제 패키지가 맡으므로 여기서는 결제의 답에 따른 주문의 동작만 본다.
// 서비스가 트랜잭션 없이 도는 것을 봐야 해서 테스트를 트랜잭션으로 묶지 않는다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class OrderRefundApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final Long memberId = TestIds.next();
    private final Long orderId = TestIds.next();
    private final Long item2 = TestIds.next();
    private final Long item3 = TestIds.next();
    private final Long refundId = TestIds.next();

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoBean
    PaymentFacade payments;

    MockMvc mockMvc;

    // 1시간 전에 결제가 확정된 주문 하나. 700원과 500원 회차가 들어 있다.
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.update("INSERT INTO orders (id, member_id, order_no, total_amount, status, created_at) VALUES (?, ?, ?, 1200, 'PAID', now())",
                orderId, memberId, orderId.toString());
        insertPaidItem(item2, 700);
        insertPaidItem(item3, 500);
        given(payments.requestRefund(any(), any(), any(), any(), any())).willReturn(new RefundResult(refundId, RefundStatus.REQUESTED));
    }

    @Test
    @DisplayName("항목마다 결제에 한 번씩 맡기고, 요청한 순서대로 결과를 따로 돌려준다")
    void requestsRefundPerItem() throws Exception {
        Long failedId = TestIds.next();
        given(payments.requestRefund(any(), eq(item2), any(), any(), any())).willReturn(new RefundResult(failedId, RefundStatus.FAILED));

        refund(item3, item2).andExpect(status().isOk())
                .andExpect(jsonPath("$.refunds[*].orderItemId", contains(item3, item2)))
                .andExpect(jsonPath("$.refunds[*].status", contains("REQUESTED", "FAILED")))
                .andExpect(jsonPath("$.refunds[*].refundId", contains(refundId, failedId)))
                .andExpect(jsonPath("$.refunds[*].amount", contains(500.0, 700.0)));

        verify(payments).requestRefund(orderId, item3, entitlementId(item3), memberId, new BigDecimal("500.00"));
        verify(payments).requestRefund(orderId, item2, entitlementId(item2), memberId, new BigDecimal("700.00"));
    }

    @Test
    @DisplayName("C1, C4. 처리 중이거나 이미 읽어 거절되면 항목과 이용권이 그대로다")
    void keepsItemUntilRefundCompletes() throws Exception {
        for (RefundStatus result : List.of(RefundStatus.REQUESTED, RefundStatus.UNKNOWN, RefundStatus.FAILED)) {
            given(payments.requestRefund(any(), any(), any(), any(), any())).willReturn(new RefundResult(refundId, result));

            refund(item2).andExpect(status().isOk()).andExpect(jsonPath("$.refunds[0].status").value(result.name()));

            assertThat(statusOf(item2)).isEqualTo("PAID");
            assertThat(revoked(item2)).isFalse();
        }
    }

    @Test
    @DisplayName("결제를 트랜잭션 밖에서 부르고, 예외가 나면 남은 항목은 요청하지 않는다")
    void stopsWhenPaymentThrows() throws Exception {
        given(payments.requestRefund(any(), eq(item2), any(), any(), any())).willAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            throw new IllegalStateException("결제 오류");
        });

        refund(item2, item3).andExpect(status().isInternalServerError());

        verify(payments, never()).requestRefund(any(), eq(item3), any(), any(), any());
    }

    @Test
    @DisplayName("C6. 결제 후 72시간이 지난 항목이 섞이면 결제를 부르지 않고 전체를 거절한다")
    void rejectsExpiredItem() throws Exception {
        jdbcTemplate.update("UPDATE order_item SET ends_at = now() - interval '1 second' WHERE id = ?", item3);     // 72시간 대여라 72시간 1초 전 결제가 된다

        assertRejected(refund(item2, item3).andExpect(status().isConflict()), "REFUND_PERIOD_EXPIRED");
    }

    @Test
    @DisplayName("이미 환불된 항목이 섞이면 결제를 부르지 않고 전체를 거절한다")
    void rejectsRefundedItem() throws Exception {
        jdbcTemplate.update("UPDATE order_item SET status = 'REFUNDED' WHERE id = ?", item3);

        assertRejected(refund(item2, item3).andExpect(status().isConflict()), "ORDER_ITEM_NOT_REFUNDABLE");
    }

    @Test
    @DisplayName("없는 주문과 남의 주문은 똑같이 ORDER_NOT_FOUND, 주문에 없는 항목은 ORDER_ITEM_NOT_FOUND다")
    void rejectsUnknownTargets() throws Exception {
        assertRejected(refundAs(TestIds.next(), orderId, item2).andExpect(status().isNotFound()), "ORDER_NOT_FOUND");
        assertRejected(refundAs(memberId, TestIds.next(), item2).andExpect(status().isNotFound()), "ORDER_NOT_FOUND");
        assertRejected(refund(item2, TestIds.next()).andExpect(status().isNotFound()), "ORDER_ITEM_NOT_FOUND");
    }

    @Test
    @DisplayName("항목이 없거나, 겹치거나, 50개를 넘으면 VALIDATION_FAILED다. 50개까지는 받는다")
    void validatesItemIds() throws Exception {
        for (Long[] itemIds : List.of(new Long[0], new Long[]{item2, item2}, randomIds(51)))
            assertRejected(refund(itemIds).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("orderItemIds")), "VALIDATION_FAILED");

        for (int count : new int[]{49, 50})     // 입력 검사를 지나 항목을 찾는 데까지 간다
            assertRejected(refund(randomIds(count)).andExpect(status().isNotFound()), "ORDER_ITEM_NOT_FOUND");
    }

    private void assertRejected(ResultActions result, String code) throws Exception {
        result.andExpect(jsonPath("$.code").value(code));
        verify(payments, never()).requestRefund(any(), any(), any(), any(), any());
    }

    private static Long[] randomIds(int count) {
        return Stream.generate(TestIds::next).limit(count).toArray(Long[]::new);
    }

    private ResultActions refund(Long... itemIds) throws Exception {
        return refundAs(memberId, orderId, itemIds);
    }

    private ResultActions refundAs(Long memberId, Long orderId, Long... itemIds) throws Exception {
        String body = Arrays.stream(itemIds).map(String::valueOf).collect(Collectors.joining(",", "{\"orderItemIds\": [", "]}"));
        return mockMvc.perform(post("/orders/{orderId}/refunds", orderId).header("memberId", memberId)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void insertPaidItem(Long itemId, int price) {
        Long unitId = TestIds.next();
        jdbcTemplate.update("""
                INSERT INTO order_item (id, order_id, member_id, unit_id, creator_id, price, duration_seconds, status, ends_at)
                VALUES (?, ?, ?, ?, ?, ?, 259200, 'PAID', now() + interval '71 hours')
                """, itemId, orderId, memberId, unitId, TestIds.next(), price);
        jdbcTemplate.update("""
                INSERT INTO rental_entitlement (order_item_id, member_id, unit_id, starts_at, ends_at, event_sequence)
                VALUES (?, ?, ?, now() - interval '1 hour', now() + interval '71 hours', 1)
                """, itemId, memberId, unitId);
    }

    private Long entitlementId(Long itemId) {
        return jdbcTemplate.queryForObject("SELECT id FROM rental_entitlement WHERE order_item_id = ?", Long.class, itemId);
    }

    private String statusOf(Long itemId) {
        return jdbcTemplate.queryForObject("SELECT status FROM order_item WHERE id = ?", String.class, itemId);
    }

    private boolean revoked(Long itemId) {
        return jdbcTemplate.queryForObject("SELECT revoked_at IS NOT NULL FROM rental_entitlement WHERE order_item_id = ?", Boolean.class, itemId);
    }
}
