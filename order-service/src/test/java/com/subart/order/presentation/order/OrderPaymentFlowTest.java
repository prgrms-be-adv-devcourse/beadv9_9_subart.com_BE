package com.subart.order.presentation.order;

import com.jayway.jsonpath.JsonPath;
import com.subart.order.TestIds;
import com.subart.order.application.order.UnitReader;
import com.subart.order.application.order.UnitSnapshot;
import com.subart.payment.application.event.PaymentConfirmedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 주문 API부터 결제 확정, 주문 조회 API까지 실제 PostgreSQL로 이어서 본다.
// 결제 승인 API가 아직 없어, 결제가 발행할 PaymentConfirmedEvent를 테스트가 대신 발행한다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class OrderPaymentFlowTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    WebApplicationContext context;

    @Autowired
    ApplicationEventPublisher events;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @MockitoBean
    UnitReader unitReader;

    @Test
    @DisplayName("HTTP로 주문하고 결제가 확정되면, 조회한 주문이 PAID이고 정산과 content-service에 보낼 이벤트가 저장된다")
    void paysOrderedUnits() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        Long memberId = TestIds.next();
        Long unit2 = TestIds.next();
        Long unit3 = TestIds.next();
        given(unitReader.findAll(any())).willReturn(List.of(unit(unit2), unit(unit3)));

        String created = mockMvc.perform(post("/orders").header("memberId", memberId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"unitIds\": [%d, %d]}".formatted(unit2, unit3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Long orderId = JsonPath.<Number>read(created, "$.orderId").longValue();

        Long paymentId = TestIds.next();
        Instant approvedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        transaction.executeWithoutResult(status -> events.publishEvent(new PaymentConfirmedEvent(paymentId, orderId, approvedAt)));

        mockMvc.perform(get("/orders/{orderId}", orderId).header("memberId", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.items[*].status", contains("PAID", "PAID")))
                .andExpect(jsonPath("$.items[*].rentalEndsAt", everyItem(is(approvedAt.plus(Duration.ofHours(72)).toString()))));
        assertThat(jdbcTemplate.queryForList("""
                SELECT event_type FROM outbox_event
                WHERE (event_type = 'PAYMENT_CONFIRMED' AND aggregate_id = ?)
                   OR (event_type = 'ENTITLEMENT_GRANTED' AND (payload ->> 'memberId')::bigint = ?)
                """, String.class, paymentId, memberId))
                .containsExactlyInAnyOrder("PAYMENT_CONFIRMED", "ENTITLEMENT_GRANTED", "ENTITLEMENT_GRANTED");
    }

    private static UnitSnapshot unit(Long unitId) {
        return new UnitSnapshot(unitId, TestIds.next(), new BigDecimal("700"), 259_200, true);
    }
}
