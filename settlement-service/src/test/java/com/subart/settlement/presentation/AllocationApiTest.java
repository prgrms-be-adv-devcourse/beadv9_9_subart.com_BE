package com.subart.settlement.presentation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 배분 생성 API를 컨트롤러에서 DB까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 테스트마다 주문 항목과 창작자 id를 새로 만든다. 앞 테스트가 넣은 배분이 남아도 겹치지 않는다.
// - 테스트에 @Transactional을 붙이지 않는다. 동시 요청 테스트가 여러 스레드에서 실제로 커밋해야 한다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class AllocationApiTest {

    private static final String PATH = "/internal/settlements/allocations";
    private static final String PROBLEM_JSON = "application/problem+json";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    WebApplicationContext context;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final UUID orderItemId = UUID.randomUUID();
    private final UUID creatorId = UUID.randomUUID();

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("새 요청이면 201과 계산된 배분을 돌려주고 DB에 한 건 저장한다")
    void createsAllocation() throws Exception {
        send(body("1000"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.orderItemId").value(orderItemId.toString()))
            .andExpect(jsonPath("$.creatorId").value(creatorId.toString()))
            .andExpect(jsonPath("$.revenueSourceType").value("RENTAL_SALE"))
            .andExpect(jsonPath("$.basisAmount").value(1000.00))
            .andExpect(jsonPath("$.creatorRateBps").value(8000))
            .andExpect(jsonPath("$.creatorAmount").value(800.00))
            .andExpect(jsonPath("$.platformAmount").value(200.00))
            .andExpect(jsonPath("$.status").value("CALCULATED"))
            .andExpect(jsonPath("$.approvedAt").value("2026-12-15T01:00:00Z"))
            .andExpect(jsonPath("$.recognizedAt").doesNotExist());

        assertThat(countAllocations()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 요청을 다시 보내면 200과 같은 배분을 돌려주고 DB에는 한 건만 있다")
    void returnsExistingAllocation() throws Exception {
        String firstId = idOf(send(body("1000")).andExpect(status().isCreated()));

        String secondId = idOf(send(body("1000.00")).andExpect(status().isOk()));

        assertThat(secondId).isEqualTo(firstId);
        assertThat(countAllocations()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 주문 항목을 다른 기준액으로 보내면 409 ALLOCATION_CONFLICT이고 기존 배분은 그대로다")
    void rejectsDifferentAmount() throws Exception {
        send(body("1000")).andExpect(status().isCreated());

        send(body("2000"))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("ALLOCATION_CONFLICT"));

        assertThat(countAllocations()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
            "SELECT basis_amount FROM allocation WHERE order_item_id = ?", java.math.BigDecimal.class, orderItemId))
            .isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("같은 주문 항목을 다른 결제 승인 시각으로 보내면 409 ALLOCATION_CONFLICT")
    void rejectsDifferentRecognizedAt() throws Exception {
        send(body("1000")).andExpect(status().isCreated());

        send(body("1000").replace("2026-12-15T01:00:00Z", "2027-01-01T00:00:00Z"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("ALLOCATION_CONFLICT"));

        assertThat(countAllocations()).isEqualTo(1);
    }

    @Test
    @DisplayName("나노초까지 있는 시각으로 보낸 요청을 다시 보내도 200이다 (DB는 마이크로초까지 저장한다)")
    void acceptsRetryWithNanosecondRecognizedAt() throws Exception {
        String body = body("1000").replace("2026-12-15T01:00:00Z", "2026-12-15T01:00:00.123456789Z");

        send(body).andExpect(status().isCreated());
        send(body).andExpect(status().isOk());

        assertThat(countAllocations()).isEqualTo(1);
    }

    @ParameterizedTest(name = "기준액 {0}")
    @ValueSource(strings = {"0", "-1", "10.005", "123456789012345678"})
    @DisplayName("기준액이 0 이하이거나 자릿수를 넘으면 400 VALIDATION_FAILED이고 저장하지 않는다")
    void rejectsInvalidAmount(String basisAmount) throws Exception {
        send(body(basisAmount))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertThat(countAllocations()).isZero();
    }

    @Test
    @DisplayName("필수 값이 빠지면 400 VALIDATION_FAILED")
    void rejectsMissingField() throws Exception {
        String withoutCreator = """
            {"orderItemId": "%s", "revenueSourceType": "RENTAL_SALE",
             "basisAmount": 1000, "approvedAt": "2026-12-15T01:00:00Z"}""".formatted(orderItemId);

        send(withoutCreator)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertThat(countAllocations()).isZero();
    }

    @Test
    @DisplayName("결제 승인 시각을 옛 이름(recognizedAt)으로 보내면 필수 값 누락으로 400이다")
    void rejectsOldFieldName() throws Exception {
        send(body("1000").replace("approvedAt", "recognizedAt"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertThat(countAllocations()).isZero();
    }

    @Test
    @DisplayName("없는 매출 유형이면 400이고 저장하지 않는다")
    void rejectsUnknownRevenueSourceType() throws Exception {
        send(body("1000").replace("RENTAL_SALE", "AD_REVENUE"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        assertThat(countAllocations()).isZero();
    }

    @Test
    @DisplayName("같은 요청 여러 개가 동시에 와도 배분은 하나만 생기고 모두 같은 배분을 받는다")
    void createsOnlyOneAllocationForConcurrentRequests() throws Exception {
        int requests = 8;
        String body = body("1000");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requests);
        List<Future<MockHttpServletResponse>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();      // 모든 스레드가 준비된 뒤 한꺼번에 보낸다
                    return send(body).andReturn().getResponse();
                }));
            }
            start.countDown();

            List<Integer> statuses = new ArrayList<>();
            List<String> ids = new ArrayList<>();
            for (Future<MockHttpServletResponse> future : futures) {
                MockHttpServletResponse response = future.get();
                statuses.add(response.getStatus());
                ids.add(jsonMapper.readTree(response.getContentAsString()).path("id").asString());
            }

            assertThat(statuses).allMatch(status -> status == 200 || status == 201);
            assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
            assertThat(ids).doesNotContain("").containsOnly(ids.get(0));
            assertThat(countAllocations()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("OpenAPI 문서에 배분 생성 API와 응답 코드가 나온다")
    void exposesOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/internal/settlements/allocations'].post.operationId").value("createAllocation"))
            .andExpect(jsonPath("$.paths['/internal/settlements/allocations'].post.responses['201']").exists())
            .andExpect(jsonPath("$.paths['/internal/settlements/allocations'].post.responses['200']").exists())
            .andExpect(jsonPath("$.paths['/internal/settlements/allocations'].post.responses['400']").exists())
            .andExpect(jsonPath("$.paths['/internal/settlements/allocations'].post.responses['409']").exists());
    }

    private ResultActions send(String body) throws Exception {
        return mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // 이 테스트의 주문 항목·창작자로 만든 요청 본문. 기준액은 JSON 숫자로 넣는다
    private String body(String basisAmount) {
        return """
            {"orderItemId": "%s", "creatorId": "%s", "revenueSourceType": "RENTAL_SALE",
             "basisAmount": %s, "approvedAt": "2026-12-15T01:00:00Z"}"""
            .formatted(orderItemId, creatorId, basisAmount);
    }

    private String idOf(ResultActions result) throws Exception {
        JsonNode json = jsonMapper.readTree(result.andReturn().getResponse().getContentAsString());
        return json.path("id").asString();
    }

    private int countAllocations() {
        return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM allocation WHERE order_item_id = ?", Integer.class, orderItemId);
    }
}
