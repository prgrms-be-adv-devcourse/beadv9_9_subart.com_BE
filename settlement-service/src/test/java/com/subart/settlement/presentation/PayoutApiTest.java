package com.subart.settlement.presentation;

import com.subart.settlement.TestIds;
import com.subart.settlement.application.AllocationCommandService;
import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.application.MonthlySettlementInfo;
import com.subart.settlement.application.MonthlySettlementService;
import com.subart.settlement.domain.RevenueSourceType;
import com.subart.settlement.infrastructure.payout.FakePayoutGateway;
import com.subart.settlement.infrastructure.payout.FakePayoutGateway.Mode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 지급, 재처리, 결과 조회를 컨트롤러에서 DB까지 이어서 본다. 지급사는 가짜(FakePayoutGateway)다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 세 API는 대상을 한꺼번에 처리한다. 앞 테스트가 남긴 정산서·지급 요청도 함께 처리되므로,
//   테스트마다 창작자를 새로 만들고 응답에서 그 창작자의 지급만 골라 본다.
// - 정산서는 2026년 11월분을 쓴다. 지급 예정일이 2026-12-15라 이미 지급할 때가 됐다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PayoutApiTest {

    private static final String PATH = "/internal/settlements/payouts";
    private static final Instant NOVEMBER = Instant.parse("2026-11-15T03:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    AllocationCommandService allocationCommandService;

    @Autowired
    MonthlySettlementService monthlySettlementService;

    @Autowired
    FakePayoutGateway payoutGateway;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final Long creatorId = TestIds.random();

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        payoutGateway.setMode(Mode.SUCCEED);
    }

    @Test
    @DisplayName("이체가 성공하면 정산서는 PAID, 지급 요청은 SUCCEEDED, 배분은 SETTLED가 되고 원장에 한 줄이 남는다")
    void paysReadySettlement() throws Exception {
        UUID first = allocate("1000");      // 창작자 몫 800
        UUID second = allocate("1500");     // 창작자 몫 1200
        UUID settlementId = readySettlement();

        JsonNode payout = mine(call(PATH));

        assertThat(payout.path("settlementId").asString()).isEqualTo(settlementId.toString());
        assertThat(payout.path("amount").decimalValue()).isEqualByComparingTo("2000");
        assertThat(payout.path("settlementStatus").asString()).isEqualTo("PAID");
        assertThat(payout.path("payoutRequestStatus").asString()).isEqualTo("SUCCEEDED");
        assertThat(payout.path("providerTransferId").asString()).startsWith("FAKE-");

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(allocationStatus(first)).isEqualTo("SETTLED");
        assertThat(allocationStatus(second)).isEqualTo("SETTLED");

        Map<String, Object> request = payoutRequest(settlementId);
        assertThat(request.get("status")).isEqualTo("SUCCEEDED");
        assertThat(request.get("obligation_key")).isEqualTo("SETTLEMENT:" + settlementId);
        assertThat((BigDecimal) request.get("requested_amount")).isEqualByComparingTo("2000");

        Map<String, Object> entry = jdbcTemplate.queryForMap(
            "SELECT * FROM payout_entry WHERE monthly_settlement_id = ?", settlementId);
        assertThat(entry.get("entry_type")).isEqualTo("TRANSFER");
        assertThat(entry.get("payout_request_id")).isEqualTo(request.get("id"));
        assertThat((BigDecimal) entry.get("signed_amount")).isEqualByComparingTo("2000");
    }

    @Test
    @DisplayName("다시 실행해도 지급이 끝난 정산서는 다시 지급하지 않는다")
    void doesNotPayTwice() throws Exception {
        allocate("1000");
        UUID settlementId = readySettlement();
        mine(call(PATH));

        assertThat(of(call(PATH)).isMissingNode()).isTrue();
        assertThat(of(call(PATH + "/retry")).isMissingNode()).isTrue();
        assertThat(of(call(PATH + "/inquire")).isMissingNode()).isTrue();
        assertThat(countPayoutRequests(settlementId)).isEqualTo(1);
        assertThat(countEntries(settlementId)).isEqualTo(1);
    }

    @Test
    @DisplayName("지급을 동시에 여러 번 실행해도 한 정산서에 지급 요청과 원장은 하나다")
    void paysOnceUnderConcurrentRuns() throws Exception {
        allocate("1000");
        UUID settlementId = readySettlement();

        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Integer> task = () -> {
                    start.await();
                    return mockMvc.perform(post(PATH)).andReturn().getResponse().getStatus();
                };
                futures.add(executor.submit(task));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                assertThat(future.get()).isEqualTo(200);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(countPayoutRequests(settlementId)).isEqualTo(1);
        assertThat(countEntries(settlementId)).isEqualTo(1);
    }

    @Test
    @DisplayName("이체가 실패하면 지급 요청은 FAILED, 정산서는 PROCESSING에 남고 원장에는 남지 않는다")
    void leavesFailedRequest() throws Exception {
        UUID allocationId = allocate("1000");
        UUID settlementId = readySettlement();
        payoutGateway.setMode(Mode.FAIL);

        JsonNode payout = mine(call(PATH));

        assertThat(payout.path("settlementStatus").asString()).isEqualTo("PROCESSING");
        assertThat(payout.path("payoutRequestStatus").asString()).isEqualTo("FAILED");
        assertThat(payout.path("providerTransferId").isNull()).isTrue();
        assertThat(settlementStatus(settlementId)).isEqualTo("PROCESSING");
        assertThat(allocationStatus(allocationId)).isEqualTo("BATCHED");
        assertThat(countEntries(settlementId)).isZero();
    }

    @Test
    @DisplayName("실패한 지급을 재처리하면 멱등 키를 새로 만들어 다시 보내고, 성공하면 PAID가 된다")
    void retriesFailedRequestWithNewKey() throws Exception {
        UUID allocationId = allocate("1000");
        UUID settlementId = readySettlement();
        payoutGateway.setMode(Mode.FAIL);
        mine(call(PATH));
        Object failedKey = payoutRequest(settlementId).get("provider_request_key");

        payoutGateway.setMode(Mode.SUCCEED);
        JsonNode retried = mine(call(PATH + "/retry"));

        assertThat(retried.path("settlementStatus").asString()).isEqualTo("PAID");
        assertThat(retried.path("payoutRequestStatus").asString()).isEqualTo("SUCCEEDED");
        assertThat(payoutRequest(settlementId).get("provider_request_key")).isNotEqualTo(failedKey);
        assertThat(allocationStatus(allocationId)).isEqualTo("SETTLED");
        assertThat(countPayoutRequests(settlementId)).isEqualTo(1);
        assertThat(countEntries(settlementId)).isEqualTo(1);
    }

    @Test
    @DisplayName("응답이 없으면 UNKNOWN으로 남고 재처리는 건드리지 않는다. 결과를 조회해 이체됐으면 PAID가 된다")
    void inquiresUnknownRequestInsteadOfResending() throws Exception {
        UUID allocationId = allocate("1000");
        UUID settlementId = readySettlement();
        payoutGateway.setMode(Mode.TIMEOUT_THEN_SUCCEEDED);

        JsonNode payout = mine(call(PATH));

        assertThat(payout.path("payoutRequestStatus").asString()).isEqualTo("UNKNOWN");
        assertThat(payout.path("settlementStatus").asString()).isEqualTo("PROCESSING");
        assertThat(countEntries(settlementId)).isZero();
        Object sentKey = payoutRequest(settlementId).get("provider_request_key");

        // 재처리는 UNKNOWN을 다시 보내지 않는다
        payoutGateway.setMode(Mode.SUCCEED);
        assertThat(of(call(PATH + "/retry")).isMissingNode()).isTrue();
        assertThat(payoutRequest(settlementId).get("status")).isEqualTo("UNKNOWN");

        JsonNode inquired = mine(call(PATH + "/inquire"));

        assertThat(inquired.path("payoutRequestStatus").asString()).isEqualTo("SUCCEEDED");
        assertThat(inquired.path("settlementStatus").asString()).isEqualTo("PAID");
        assertThat(payoutRequest(settlementId).get("provider_request_key")).isEqualTo(sentKey);
        assertThat(allocationStatus(allocationId)).isEqualTo("SETTLED");
        assertThat(countEntries(settlementId)).isEqualTo(1);
    }

    @Test
    @DisplayName("결과를 조회해 이체되지 않았으면 FAILED가 되고, 그 뒤 재처리로 지급할 수 있다")
    void inquiredFailureCanBeRetried() throws Exception {
        allocate("1000");
        UUID settlementId = readySettlement();
        payoutGateway.setMode(Mode.TIMEOUT_THEN_FAILED);
        mine(call(PATH));

        JsonNode inquired = mine(call(PATH + "/inquire"));

        assertThat(inquired.path("payoutRequestStatus").asString()).isEqualTo("FAILED");
        assertThat(inquired.path("settlementStatus").asString()).isEqualTo("PROCESSING");
        assertThat(countEntries(settlementId)).isZero();

        payoutGateway.setMode(Mode.SUCCEED);
        JsonNode retried = mine(call(PATH + "/retry"));

        assertThat(retried.path("settlementStatus").asString()).isEqualTo("PAID");
        assertThat(countEntries(settlementId)).isEqualTo(1);
    }

    @Test
    @DisplayName("정산금이 0원이면 지급 요청 없이 PAID가 되고 배분은 SETTLED가 된다")
    void closesZeroAmountSettlementWithoutPayout() throws Exception {
        UUID allocationId = allocate("0.01");    // 창작자 몫 0.008원 → 반올림해 0원
        UUID settlementId = readySettlement();

        JsonNode payout = mine(call(PATH));

        assertThat(payout.path("amount").decimalValue()).isEqualByComparingTo("0");
        assertThat(payout.path("settlementStatus").asString()).isEqualTo("PAID");
        assertThat(payout.path("payoutRequestId").isNull()).isTrue();
        assertThat(payout.path("payoutRequestStatus").isNull()).isTrue();
        assertThat(allocationStatus(allocationId)).isEqualTo("SETTLED");
        assertThat(countPayoutRequests(settlementId)).isZero();
        assertThat(countEntries(settlementId)).isZero();
    }

    @Test
    @DisplayName("지급 예정일이 되지 않은 정산서는 지급하지 않는다")
    void doesNotPayBeforeScheduledDate() throws Exception {
        allocate("1000");
        UUID settlementId = readySettlement();
        jdbcTemplate.update("UPDATE monthly_settlement SET scheduled_payout_date = DATE '2999-01-15' WHERE id = ?", settlementId);

        assertThat(of(call(PATH)).isMissingNode()).isTrue();
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
        assertThat(countPayoutRequests(settlementId)).isZero();
    }

    @Test
    @DisplayName("확정하지 않은(DRAFT) 정산서는 지급하지 않는다")
    void doesNotPayDraftSettlement() throws Exception {
        allocate("1000");
        UUID settlementId = draftSettlement();

        assertThat(of(call(PATH)).isMissingNode()).isTrue();
        assertThat(settlementStatus(settlementId)).isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("OpenAPI 문서에 지급 API 세 개가 나온다")
    void exposesOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['" + PATH + "'].post.operationId").value("payDueSettlements"))
            .andExpect(jsonPath("$.paths['" + PATH + "/retry'].post.operationId").value("retryFailedPayouts"))
            .andExpect(jsonPath("$.paths['" + PATH + "/inquire'].post.operationId").value("inquireUnknownPayouts"));
    }

    // 이 테스트의 창작자에게 11월 배분 한 건을 만든다. 주문 항목은 매번 새로 만든다
    private UUID allocate(String basisAmount) {
        return allocationCommandService.create(new CreateAllocationCommand(
            TestIds.random(), creatorId, RevenueSourceType.RENTAL_SALE, new BigDecimal(basisAmount), NOVEMBER))
            .allocation().id();
    }

    // 이 테스트의 창작자의 11월 정산서를 만든다(DRAFT)
    private UUID draftSettlement() {
        return monthlySettlementService.createDrafts(YearMonth.of(2026, 11)).stream()
            .filter(info -> info.creatorId().equals(creatorId))
            .map(MonthlySettlementInfo::id)
            .findFirst()
            .orElseThrow();
    }

    // 만들고 확정까지 한다(READY)
    private UUID readySettlement() {
        UUID settlementId = draftSettlement();
        monthlySettlementService.confirm(settlementId);
        return settlementId;
    }

    private JsonNode call(String path) throws Exception {
        return jsonMapper.readTree(mockMvc.perform(post(path))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
    }

    // 응답에서 이 테스트의 창작자 지급
    private JsonNode mine(JsonNode response) {
        JsonNode payout = of(response);
        assertThat(payout.isMissingNode()).as("응답에 이 창작자의 지급이 있어야 한다").isFalse();
        return payout;
    }

    private JsonNode of(JsonNode response) {
        for (JsonNode payout : response.path("payouts")) {
            if (payout.path("creatorId").asLong() == creatorId) {
                return payout;
            }
        }
        return jsonMapper.missingNode();
    }

    private Map<String, Object> payoutRequest(UUID settlementId) {
        return jdbcTemplate.queryForMap("SELECT * FROM payout_request WHERE monthly_settlement_id = ?", settlementId);
    }

    private int countPayoutRequests(UUID settlementId) {
        return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM payout_request WHERE monthly_settlement_id = ?", Integer.class, settlementId);
    }

    private int countEntries(UUID settlementId) {
        return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM payout_entry WHERE monthly_settlement_id = ?", Integer.class, settlementId);
    }

    private String settlementStatus(UUID settlementId) {
        return jdbcTemplate.queryForObject("SELECT status FROM monthly_settlement WHERE id = ?", String.class, settlementId);
    }

    private String allocationStatus(UUID allocationId) {
        return jdbcTemplate.queryForObject("SELECT status FROM allocation WHERE id = ?", String.class, allocationId);
    }
}
