package com.subart.settlement.presentation;

import com.subart.settlement.TestIds;
import com.subart.settlement.application.AllocationCommandService;
import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.domain.RevenueSourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 월 정산서 생성과 확정을 컨트롤러에서 DB까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 생성 API는 모든 창작자를 한꺼번에 처리한다. 앞 테스트가 넣은 배분도 함께 처리되므로,
//   테스트마다 창작자를 새로 만들고 응답에서 그 창작자의 정산서만 골라 본다.
// - 정산하는 달은 이미 끝난 2026년 10월과 11월을 쓴다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MonthlySettlementApiTest {

    private static final String PATH = "/internal/settlements/monthly-settlements";
    private static final String PROBLEM_JSON = "application/problem+json";

    // 한국 시각 기준 시각. 11월은 2026-10-31T15:00Z부터 2026-11-30T15:00Z 전까지다
    private static final Instant OCTOBER = Instant.parse("2026-10-15T03:00:00Z");
    private static final Instant NOVEMBER = Instant.parse("2026-11-15T03:00:00Z");
    private static final Instant NOVEMBER_FIRST_MOMENT = Instant.parse("2026-10-31T15:00:00Z");     // 11월 1일 00:00 KST
    private static final Instant NOVEMBER_LAST_MOMENT = Instant.parse("2026-11-30T14:59:59Z");      // 11월 30일 23:59:59 KST
    private static final Instant DECEMBER_FIRST_MOMENT = Instant.parse("2026-11-30T15:00:00Z");     // 12월 1일 00:00 KST

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    AllocationCommandService allocationCommandService;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final Long creatorId = TestIds.random();

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("그 달의 배분을 창작자별로 모아 DRAFT 정산서를 만들고 배분을 BATCHED로 바꾼다")
    void createsDraftSettlement() throws Exception {
        UUID first = allocate(creatorId, "1000", NOVEMBER);     // 창작자 몫 800
        UUID second = allocate(creatorId, "1500", NOVEMBER);    // 창작자 몫 1200

        JsonNode settlement = mine(create("2026-11"));

        assertThat(settlement.path("creatorId").asLong()).isEqualTo(creatorId);
        assertThat(settlement.path("periodStartDate").asString()).isEqualTo("2026-11-01");
        assertThat(settlement.path("periodEndDateExclusive").asString()).isEqualTo("2026-12-01");
        assertThat(settlement.path("scheduledPayoutDate").asString()).isEqualTo("2026-12-15");
        assertThat(settlement.path("totalAmount").decimalValue()).isEqualByComparingTo("2000");
        assertThat(settlement.path("itemCount").asInt()).isEqualTo(2);
        assertThat(settlement.path("status").asString()).isEqualTo("DRAFT");
        assertThat(allocationStatus(first)).isEqualTo("BATCHED");
        assertThat(allocationStatus(second)).isEqualTo("BATCHED");
        assertThat(itemAllocationIds(settlement)).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("창작자가 다르면 정산서도 따로 만든다")
    void createsSettlementPerCreator() throws Exception {
        Long otherCreator = TestIds.random();
        allocate(creatorId, "1000", NOVEMBER);
        allocate(otherCreator, "3000", NOVEMBER);

        JsonNode response = create("2026-11");

        assertThat(of(response, creatorId).path("totalAmount").decimalValue()).isEqualByComparingTo("800");
        assertThat(of(response, otherCreator).path("totalAmount").decimalValue()).isEqualByComparingTo("2400");
    }

    @Test
    @DisplayName("한국 시각으로 그 달에 인식된 배분만 넣는다. 다음 달 1일 00:00의 배분은 넣지 않는다")
    void includesOnlyAllocationsRecognizedInPeriodInSeoulTime() throws Exception {
        UUID firstMoment = allocate(creatorId, "1000", NOVEMBER_FIRST_MOMENT);
        UUID lastMoment = allocate(creatorId, "1000", NOVEMBER_LAST_MOMENT);
        UUID nextMonth = allocate(creatorId, "1000", DECEMBER_FIRST_MOMENT);

        JsonNode settlement = mine(create("2026-11"));

        assertThat(itemAllocationIds(settlement)).containsExactlyInAnyOrder(firstMoment, lastMoment);
        assertThat(allocationStatus(nextMonth)).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("다시 실행해도 정산서는 하나이고, 새로 도착한 배분만 DRAFT 정산서에 더한다")
    void rerunAddsOnlyNewAllocations() throws Exception {
        allocate(creatorId, "1000", NOVEMBER);
        String settlementId = mine(create("2026-11")).path("id").asString();

        // 넣을 것이 없으면 이 창작자의 정산서는 응답에 없다
        assertThat(of(create("2026-11"), creatorId).isMissingNode()).isTrue();

        allocate(creatorId, "1500", NOVEMBER);
        JsonNode again = mine(create("2026-11"));

        assertThat(again.path("id").asString()).isEqualTo(settlementId);
        assertThat(again.path("itemCount").asInt()).isEqualTo(2);
        assertThat(again.path("totalAmount").decimalValue()).isEqualByComparingTo("2000");
        assertThat(countSettlements(creatorId)).isEqualTo(1);
    }

    @Test
    @DisplayName("확정한 달에 늦게 도착한 배분은 그 달 정산서에 넣지 않고 다음 달 정산서에 넣는다")
    void carriesLateAllocationOverToNextMonth() throws Exception {
        allocate(creatorId, "1000", OCTOBER);
        String octoberId = mine(create("2026-10")).path("id").asString();
        confirm(octoberId).andExpect(status().isOk());

        UUID late = allocate(creatorId, "1500", OCTOBER);    // 10월분인데 확정 뒤에 도착했다

        assertThat(of(create("2026-10"), creatorId).isMissingNode()).isTrue();
        assertThat(allocationStatus(late)).isEqualTo("CALCULATED");

        JsonNode november = mine(create("2026-11"));

        assertThat(november.path("periodStartDate").asString()).isEqualTo("2026-11-01");
        assertThat(itemAllocationIds(november)).containsExactly(late);
        assertThat(allocationStatus(late)).isEqualTo("BATCHED");
        assertThat(jdbcTemplate.queryForObject(
            "SELECT total_amount FROM monthly_settlement WHERE id = ?", BigDecimal.class, UUID.fromString(octoberId)))
            .isEqualByComparingTo("800");
    }

    @Test
    @DisplayName("아직 끝나지 않은 달은 400 SETTLEMENT_PERIOD_NOT_ENDED")
    void rejectsPeriodNotEnded() throws Exception {
        send(PATH, "{\"period\": \"2999-01\"}")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("SETTLEMENT_PERIOD_NOT_ENDED"));
    }

    @Test
    @DisplayName("period가 없으면 400 VALIDATION_FAILED, 형식이 틀리면 400")
    void rejectsInvalidPeriod() throws Exception {
        send(PATH, "{}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        send(PATH, "{\"period\": \"2026/11\"}")
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("일괄 확정하면 그 달의 DRAFT 정산서가 READY가 되고, 다시 확정하면 응답에 없다")
    void confirmsAllDraftsOfPeriod() throws Exception {
        allocate(creatorId, "1000", NOVEMBER);
        String settlementId = mine(create("2026-11")).path("id").asString();

        JsonNode confirmed = of(json(send(PATH + "/confirm", "{\"period\": \"2026-11\"}").andExpect(status().isOk())), creatorId);

        assertThat(confirmed.path("id").asString()).isEqualTo(settlementId);
        assertThat(confirmed.path("status").asString()).isEqualTo("READY");
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
        assertThat(of(json(send(PATH + "/confirm", "{\"period\": \"2026-11\"}")), creatorId).isMissingNode()).isTrue();
    }

    @Test
    @DisplayName("한 건 확정은 READY를 돌려주고, 이미 READY여도 200이다")
    void confirmsOneSettlement() throws Exception {
        allocate(creatorId, "1000", NOVEMBER);
        String settlementId = mine(create("2026-11")).path("id").asString();

        confirm(settlementId)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("READY"))
            .andExpect(jsonPath("$.totalAmount").value(800.00));
        confirm(settlementId)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("READY"));
    }

    @Test
    @DisplayName("없는 정산서를 확정하면 404 MONTHLY_SETTLEMENT_NOT_FOUND")
    void rejectsConfirmingUnknownSettlement() throws Exception {
        confirm(UUID.randomUUID().toString())
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("MONTHLY_SETTLEMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("지급이 끝난 정산서를 확정하면 409 MONTHLY_SETTLEMENT_NOT_CONFIRMABLE")
    void rejectsConfirmingPaidSettlement() throws Exception {
        allocate(creatorId, "1000", NOVEMBER);
        String settlementId = mine(create("2026-11")).path("id").asString();
        // 지급 기능이 아직 없어 상태를 직접 바꾼다
        jdbcTemplate.update("UPDATE monthly_settlement SET status = 'PAID' WHERE id = ?", UUID.fromString(settlementId));

        confirm(settlementId)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("MONTHLY_SETTLEMENT_NOT_CONFIRMABLE"));
    }

    @Test
    @DisplayName("OpenAPI 문서에 월 정산서 API 세 개가 나온다")
    void exposesOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['" + PATH + "'].post.operationId").value("createMonthlySettlements"))
            .andExpect(jsonPath("$.paths['" + PATH + "/confirm'].post.operationId").value("confirmMonthlySettlements"))
            .andExpect(jsonPath("$.paths['" + PATH + "/{settlementId}/confirm'].post.operationId").value("confirmMonthlySettlement"));
    }

    // 배분 한 건을 만든다. 주문 항목은 매번 새로 만든다
    private UUID allocate(Long creator, String basisAmount, Instant approvedAt) {
        return allocationCommandService.create(new CreateAllocationCommand(
            TestIds.random(), creator, RevenueSourceType.RENTAL_SALE, new BigDecimal(basisAmount), approvedAt))
            .allocation().id();
    }

    private JsonNode create(String period) throws Exception {
        return json(send(PATH, "{\"period\": \"" + period + "\"}").andExpect(status().isOk()));
    }

    private ResultActions confirm(String settlementId) throws Exception {
        return mockMvc.perform(post(PATH + "/" + settlementId + "/confirm"));
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode json(ResultActions result) throws Exception {
        return jsonMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    // 응답에서 이 테스트의 창작자 정산서
    private JsonNode mine(JsonNode response) {
        JsonNode settlement = of(response, creatorId);
        assertThat(settlement.isMissingNode()).as("응답에 이 창작자의 정산서가 있어야 한다").isFalse();
        return settlement;
    }

    private JsonNode of(JsonNode response, Long creator) {
        for (JsonNode settlement : response.path("settlements")) {
            if (settlement.path("creatorId").asLong() == creator) {
                return settlement;
            }
        }
        return jsonMapper.missingNode();
    }

    private List<UUID> itemAllocationIds(JsonNode settlement) {
        return jdbcTemplate.queryForList(
            "SELECT allocation_id FROM monthly_settlement_item WHERE monthly_settlement_id = ?",
            UUID.class, UUID.fromString(settlement.path("id").asString()));
    }

    private String allocationStatus(UUID allocationId) {
        return jdbcTemplate.queryForObject("SELECT status FROM allocation WHERE id = ?", String.class, allocationId);
    }

    private String settlementStatus(String settlementId) {
        return jdbcTemplate.queryForObject(
            "SELECT status FROM monthly_settlement WHERE id = ?", String.class, UUID.fromString(settlementId));
    }

    private int countSettlements(Long creator) {
        return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM monthly_settlement WHERE creator_id = ?", Integer.class, creator);
    }
}
