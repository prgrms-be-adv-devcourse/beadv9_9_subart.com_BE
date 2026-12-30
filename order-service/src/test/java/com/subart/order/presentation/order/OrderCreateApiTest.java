package com.subart.order.presentation.order;

import com.jayway.jsonpath.JsonPath;
import com.subart.common.error.BusinessException;
import com.subart.order.TestIds;
import com.subart.order.application.order.UnitReader;
import com.subart.order.application.order.UnitSnapshot;
import com.subart.order.domain.OrderErrorCode;
import com.subart.payment.application.PaymentFacade;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 주문 생성을 컨트롤러에서 실제 PostgreSQL까지 이어서 본다. A로 시작하는 번호는 spec.md 10장의 인수 조건이다.
// 부분 유니크와 잠금 대기를 봐야 해서 테스트를 트랜잭션으로 묶지 않는다. 테스트마다 다른 회원을 써서 서로 섞이지 않는다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class OrderCreateApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private final Long memberId = TestIds.next();
    private final Long unit2 = TestIds.next();
    private final Long unit3 = TestIds.next();
    private final Map<Long, BigDecimal> prices = new ConcurrentHashMap<>();     // 기본은 700원
    private final Set<Long> notForSale = ConcurrentHashMap.newKeySet();

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoBean
    UnitReader unitReader;

    @MockitoBean
    PaymentFacade payments;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        given(payments.failIfReady(any())).willReturn(true);
        given(unitReader.findAll(any())).willAnswer(call -> call.<Collection<Long>>getArgument(0).stream()
                .map(id -> new UnitSnapshot(id, TestIds.next(), prices.getOrDefault(id, new BigDecimal("700")), 259_200, !notForSale.contains(id)))
                .toList());
    }

    @Test
    @DisplayName("A1. 회차 2개를 주문하면 결제 대기 주문과 READY 결제가 생긴다")
    void createsPendingOrder() throws Exception {
        ResultActions result = order(unit2, unit3).andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNo").value(matchesPattern("\\d{8}-[0-9A-HJKMNP-TV-Z]{8}")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(1400.0))
                .andExpect(jsonPath("$.items[*].unitId", containsInAnyOrder(unit2, unit3)))
                .andExpect(jsonPath("$.items[*].status", contains("PENDING", "PENDING")))
                .andExpect(jsonPath("$.items[*].rentalEndsAt", everyItem(nullValue())));

        Long orderId = orderId(result);
        result.andExpect(header().string("Location", "/orders/" + orderId));
        verify(payments).prepare(orderId, memberId, new BigDecimal("1400.00"));
    }

    @Test
    @DisplayName("같은 요청을 다시 보내면 200으로 같은 주문을 받고 결제를 또 만들지 않는다")
    void returnsExistingOrder() throws Exception {
        Long first = orderId(order(unit2, unit3));

        ResultActions again = order(unit3, unit2).andExpect(status().isOk());

        assertThat(orderId(again)).isEqualTo(first);
        verify(payments, times(1)).prepare(any(), any(), any());
        verify(payments, never()).failIfReady(any());
    }

    @Test
    @DisplayName("회차 정보를 확인하지 못하면 503으로 답하고 주문을 만들지 않는다")
    void failsWhenUnitLookupFails() throws Exception {
        willThrow(new BusinessException(OrderErrorCode.UNIT_LOOKUP_FAILED)).given(unitReader).findAll(any());

        order(unit2).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("UNIT_LOOKUP_FAILED"));

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM orders WHERE member_id = ?", Integer.class, memberId)).isZero();
        verify(payments, never()).prepare(any(), any(), any());
    }

    @Test
    @DisplayName("회차 조회는 트랜잭션 밖에서, 결제 생성은 트랜잭션 안에서 한다")
    void looksUpUnitsOutsideTransaction() throws Exception {
        List<Boolean> inTransaction = new ArrayList<>();
        willAnswer(call -> {
            inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive());
            return List.of(new UnitSnapshot(unit2, TestIds.next(), new BigDecimal("700"), 259_200, true));
        }).given(unitReader).findAll(any());
        willAnswer(call -> inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive()))
                .given(payments).prepare(any(), any(), any());

        order(unit2).andExpect(status().isCreated());

        assertThat(inTransaction).containsExactly(false, true);
    }

    @Test
    @DisplayName("A2. 주문 뒤 회차 가격이 바뀌어도 항목의 가격은 그대로다. 다시 주문하면 새 가격의 주문으로 바뀐다")
    void keepsPriceAtOrderTime() throws Exception {
        Long first = orderId(order(unit2));
        prices.put(unit2, new BigDecimal("1000"));

        assertThat(jdbcTemplate.queryForObject("SELECT price FROM order_item WHERE order_id = ?", BigDecimal.class, first))
                .isEqualByComparingTo("700");
        order(unit2).andExpect(status().isCreated()).andExpect(jsonPath("$.totalAmount").value(1000.0));
        assertThat(statusOf(first)).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("A3. 같은 회차를 동시에 20번 주문하면 결제 대기 항목은 하나이고, 다시 주문하면 그 주문을 받는다")
    void createsOneOrderForConcurrentRequests() throws Exception {
        List<Long[]> requests = IntStream.range(0, 20).mapToObj(i -> new Long[]{unit2}).toList();

        assertThat(orderConcurrently(requests)).containsExactly(orderId(order(unit2).andExpect(status().isOk())));
        assertThat(pendingItems()).isEqualTo(1);
    }

    @Test
    @DisplayName("A4. 회차를 반대 순서로 동시에 주문해도 교착이 없고, 다시 주문하면 그 주문을 받는다")
    void avoidsDeadlock() throws Exception {
        List<Long[]> requests = IntStream.range(0, 20)
                .mapToObj(i -> i % 2 == 0 ? new Long[]{unit2, unit3} : new Long[]{unit3, unit2}).toList();

        assertThat(orderConcurrently(requests)).containsExactly(orderId(order(unit2, unit3).andExpect(status().isOk())));
        assertThat(pendingItems()).isEqualTo(2);
    }

    @Test
    @DisplayName("A5. 결제가 시작되지 않은 주문과 회차가 겹치면 기존 주문을 실패로 바꾸고 새로 만든다")
    void replacesReadyOrder() throws Exception {
        Long first = orderId(order(unit2));

        Long second = orderId(order(unit2, unit3).andExpect(status().isCreated()));

        assertThat(second).isNotEqualTo(first);
        assertThat(statusOf(first)).isEqualTo("FAILED");
        assertThat(itemStatusesOf(first)).containsExactly("CANCELED");
        assertThat(itemStatusesOf(second)).containsExactly("PENDING", "PENDING");
    }

    @Test
    @DisplayName("A6. 겹치는 주문의 결제가 이미 시작됐으면 409이고 기존 주문은 그대로다")
    void rejectsWhenPaymentStarted() throws Exception {
        Long first = orderId(order(unit2));
        given(payments.failIfReady(first)).willReturn(false);

        order(unit2, unit3).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_PAYMENT_IN_PROGRESS"));

        assertThat(statusOf(first)).isEqualTo("PENDING");
        assertThat(itemStatusesOf(first)).containsExactly("PENDING");
        assertThat(pendingItems()).isEqualTo(1);
    }

    @Test
    @DisplayName("A7. 대여 중인 회차가 섞이면 409이고 주문이 남지 않는다. 대여가 끝난 회차는 다시 주문할 수 있다")
    void rejectsRentedUnit() throws Exception {
        pay(orderId(order(unit2)), "1 hour");

        order(unit2, unit3).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNIT_ALREADY_RENTED"));
        assertThat(pendingItems()).isZero();

        jdbcTemplate.update("UPDATE order_item SET ends_at = now() - interval '1 second' WHERE member_id = ?", memberId);
        order(unit2, unit3).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("기존 주문을 바꾸다가 새 주문이 거절되면 기존 주문은 결제 대기로 남는다")
    void keepsOldOrderWhenReplacementIsRejected() throws Exception {
        pay(orderId(order(unit3)), "1 hour");
        Long first = orderId(order(unit2));

        order(unit2, unit3).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNIT_ALREADY_RENTED"));

        assertThat(statusOf(first)).isEqualTo("PENDING");
        assertThat(itemStatusesOf(first)).containsExactly("PENDING");
    }

    @Test
    @DisplayName("A8. 없거나 팔지 않는 회차가 하나라도 있으면 409이고 주문이 남지 않는다")
    void rejectsUnitNotForSale() throws Exception {
        notForSale.add(unit3);
        order(unit2, unit3).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNIT_NOT_FOR_SALE"));

        willReturn(List.of()).given(unitReader).findAll(any());
        order(unit2).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("UNIT_NOT_FOR_SALE"));

        assertThat(pendingItems()).isZero();
    }

    @Test
    @DisplayName("회차가 없거나, 겹치거나, 50개를 넘으면 VALIDATION_FAILED다")
    void validatesUnitIds() throws Exception {
        for (Long[] unitIds : List.of(new Long[0], new Long[]{unit2, unit2}, randomUnits(51)))
            order(unitIds).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.errors[0].field").value("unitIds"));

        order(randomUnits(50)).andExpect(status().isCreated());
    }

    private static Long[] randomUnits(int count) {
        return Stream.generate(TestIds::next).limit(count).toArray(Long[]::new);
    }

    private ResultActions order(Long... unitIds) throws Exception {
        String body = Arrays.stream(unitIds).map(String::valueOf).collect(Collectors.joining(",", "{\"unitIds\": [", "]}"));
        return mockMvc.perform(post("/orders").header("memberId", memberId).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static Long orderId(ResultActions result) throws Exception {
        return JsonPath.<Number>read(result.andReturn().getResponse().getContentAsString(), "$.orderId").longValue();
    }

    // 요청을 한꺼번에 보내고 성공한 응답의 주문 식별자를 모은다. 겹쳐서 거절된 409가 아닌 오류가 있으면 실패한다.
    private Set<Long> orderConcurrently(List<Long[]> requests) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(requests.size())) {
            List<Future<Long>> futures = new ArrayList<>();
            for (Long[] unitIds : requests)
                futures.add(executor.submit(() -> {
                    start.await();
                    ResultActions result = order(unitIds);
                    if (result.andReturn().getResponse().getStatus() == 409) {
                        result.andExpect(jsonPath("$.code").value("ORDER_PAYMENT_IN_PROGRESS"));
                        return null;
                    }
                    return orderId(result.andExpect(status().is2xxSuccessful()));
                }));
            start.countDown();
            Set<Long> orderIds = ConcurrentHashMap.newKeySet();
            for (Future<Long> future : futures) {
                Long orderId = future.get();
                if (orderId != null)
                    orderIds.add(orderId);
            }
            return orderIds;
        }
    }

    private void pay(Long orderId, String remaining) {
        jdbcTemplate.update("UPDATE orders SET status = 'PAID' WHERE id = ?", orderId);
        jdbcTemplate.update("UPDATE order_item SET status = 'PAID', ends_at = now() + ?::interval WHERE order_id = ?", remaining, orderId);
    }

    private long pendingItems() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM order_item WHERE member_id = ? AND status = 'PENDING'", Long.class, memberId);
    }

    private String statusOf(Long orderId) {
        return jdbcTemplate.queryForObject("SELECT status FROM orders WHERE id = ?", String.class, orderId);
    }

    private List<String> itemStatusesOf(Long orderId) {
        return jdbcTemplate.queryForList("SELECT status FROM order_item WHERE order_id = ?", String.class, orderId);
    }
}
