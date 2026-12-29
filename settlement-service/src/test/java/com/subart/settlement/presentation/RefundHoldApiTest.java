package com.subart.settlement.presentation;

import com.subart.settlement.application.AllocationCommandService;
import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.application.MonthlySettlementInfo;
import com.subart.settlement.application.MonthlySettlementService;
import com.subart.settlement.application.PayoutService;
import com.subart.settlement.domain.RevenueSourceType;
import com.subart.settlement.infrastructure.payout.FakePayoutGateway;
import com.subart.settlement.infrastructure.payout.FakePayoutGateway.Mode;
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
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 환불 보류 요청과 환불 결과 반영을 컨트롤러에서 DB까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 월 정산과 지급은 모든 창작자를 한꺼번에 처리한다. 테스트마다 창작자·주문 항목을 새로 만들어 서로 섞이지 않게 한다.
// - 정산서는 2026년 11월분을 쓴다. 지급 예정일이 2026-12-15라 이미 지급할 때가 됐다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class RefundHoldApiTest {

    private static final String PATH = "/internal/settlements/refund-holds";
    private static final String PROBLEM_JSON = "application/problem+json";
    private static final Instant NOVEMBER = Instant.parse("2026-11-15T03:00:00Z");
    private static final YearMonth PERIOD = YearMonth.of(2026, 11);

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
    PayoutService payoutService;

    @Autowired
    FakePayoutGateway payoutGateway;

    private final UUID creatorId = UUID.randomUUID();
    private final UUID orderItemId = UUID.randomUUID();     // 환불하려는 주문 항목
    private final UUID paymentId = UUID.randomUUID();
    private final UUID refundId = UUID.randomUUID();

    // 요청마다 1분씩 늦은 발생 시각을 붙인다. 보낸 순서가 일어난 순서다.
    // 도착 순서가 뒤바뀐 경우는 시각을 직접 정해서 보낸다
    private static final Instant FIRST_EVENT = Instant.parse("2026-12-03T04:00:00Z");
    private final AtomicLong eventCount = new AtomicLong();

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        payoutGateway.setMode(Mode.SUCCEED);
    }

    @Test
    @DisplayName("아직 정산서에 없는 배분을 보류하면 201, 배분은 HELD가 되고 보류가 배분을 가리킨다")
    void holdsCalculatedAllocation() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");

        hold()
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.orderItemId").value(orderItemId.toString()))
            .andExpect(jsonPath("$.refundId").value(refundId.toString()))
            .andExpect(jsonPath("$.count").value(1))
            .andExpect(jsonPath("$.holds[0].allocationId").value(allocationId.toString()))
            .andExpect(jsonPath("$.holds[0].creatorId").value(creatorId.toString()))
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("HELD"))
            .andExpect(jsonPath("$.holds[0].active").value(true));

        assertThat(allocationStatus(allocationId)).isEqualTo("HELD");
        Map<String, Object> row = holdRow(allocationId);
        assertThat(row.get("payment_id")).isEqualTo(paymentId);
        assertThat(row.get("creator_id")).isEqualTo(creatorId);
        assertThat(row.get("source_key")).isEqualTo("REFUND:" + refundId);
        assertThat(row.get("reason_code")).isEqualTo("REFUND");
        assertThat(row.get("is_active")).isEqualTo(true);
        assertThat(row.get("released_at")).isNull();
    }

    @Test
    @DisplayName("보류 중인 배분은 월 정산서에 들어가지 않는다")
    void heldAllocationIsNotBatched() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());

        assertThat(createSettlement()).isNull();
        assertThat(allocationStatus(allocationId)).isEqualTo("HELD");
    }

    @Test
    @DisplayName("같은 환불로 다시 요청하면 200이고 보류는 하나다")
    void sameRefundTwiceKeepsOneHold() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());

        hold()
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].active").value(true));

        assertThat(countHolds(allocationId)).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 보류 요청이 동시에 와도 보류는 하나다")
    void concurrentSameRefundKeepsOneHold() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");

        int threads = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<Integer> task = () -> {
                    start.await();
                    return hold().andReturn().getResponse().getStatus();
                };
                futures.add(executor.submit(task));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(statuses).containsOnly(200, 201);
        assertThat(statuses.stream().filter(code -> code == 201)).hasSize(1);
        assertThat(countHolds(allocationId)).isEqualTo(1);
        assertThat(allocationStatus(allocationId)).isEqualTo("HELD");
    }

    @Test
    @DisplayName("창작자가 여럿인 주문 항목은 배분마다 보류를 건다")
    void holdsEveryAllocationOfOrderItem() throws Exception {
        UUID otherCreator = UUID.randomUUID();
        UUID first = allocate(orderItemId, creatorId, "1000");
        UUID second = allocate(orderItemId, otherCreator, "1000");

        hold()
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.count").value(2));

        assertThat(allocationStatus(first)).isEqualTo("HELD");
        assertThat(allocationStatus(second)).isEqualTo("HELD");
        assertThat(holdRow(first).get("creator_id")).isEqualTo(creatorId);
        assertThat(holdRow(second).get("creator_id")).isEqualTo(otherCreator);
    }

    @Test
    @DisplayName("집계 중(DRAFT)인 정산서에 든 배분을 보류하면 항목은 남고 지급에서만 제외되어 합계가 줄어든다")
    void excludesAllocationInDraftSettlement() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");           // 창작자 몫 800
        UUID other = allocate(UUID.randomUUID(), creatorId, "1500");    // 창작자 몫 1200
        UUID settlementId = createSettlement();

        hold().andExpect(status().isCreated());

        assertThat(allocationStatus(held)).isEqualTo("HELD");
        assertThat(allocationStatus(other)).isEqualTo("BATCHED");
        assertThat(settlementStatus(settlementId)).isEqualTo("DRAFT");
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("1200");
        assertThat(itemAllocationIds(settlementId)).containsExactlyInAnyOrder(held, other);
        assertThat(excludedAllocationIds(settlementId)).containsExactly(held);

        // 합계가 제외하지 않은 항목의 합이라 그대로 확정된다
        monthlySettlementService.confirm(settlementId);
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
    }

    @Test
    @DisplayName("확정한(READY) 정산서에 든 배분을 보류하면 정산서는 READY 그대로이고, 그 배분을 뺀 나머지만 지급된다")
    void paysRestOfReadySettlement() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");           // 창작자 몫 800
        UUID other = allocate(UUID.randomUUID(), creatorId, "1500");    // 창작자 몫 1200
        UUID settlementId = readySettlement();

        hold().andExpect(status().isCreated());

        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("1200");
        assertThat(itemAllocationIds(settlementId)).containsExactlyInAnyOrder(held, other);
        assertThat(excludedAllocationIds(settlementId)).containsExactly(held);

        payoutService.payDue();

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(paidAmount(settlementId)).isEqualByComparingTo("1200");
        assertThat(allocationStatus(other)).isEqualTo("SETTLED");
        assertThat(allocationStatus(held)).isEqualTo("HELD");       // 지급하지 않았다
    }

    @Test
    @DisplayName("정산서의 배분이 모두 보류 중이면 지급할 돈이 없어 지급 요청 없이 끝나고, 배분은 HELD 그대로다")
    void closesSettlementWithoutPayoutWhenEveryAllocationIsHeld() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("0");

        payoutService.payDue();

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(countPayoutRequests(settlementId)).isZero();
        assertThat(allocationStatus(held)).isEqualTo("HELD");
    }

    @Test
    @DisplayName("환불이 성공하면 배분은 VOID, 보류는 해제되고, 정산서 항목은 지급에서 제외한 채로 남는다")
    void refundSucceededVoidsAllocationAndKeepsItemExcluded() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");           // 창작자 몫 800
        UUID other = allocate(UUID.randomUUID(), creatorId, "1500");    // 창작자 몫 1200
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());

        release("SUCCEEDED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("VOID"))
            .andExpect(jsonPath("$.holds[0].active").value(false))
            .andExpect(jsonPath("$.holds[0].releasedAt").isNotEmpty());

        assertThat(allocationStatus(held)).isEqualTo("VOID");
        assertThat(holdRow(held).get("is_active")).isEqualTo(false);
        assertThat(holdRow(held).get("released_at")).isNotNull();
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");      // 다시 확정할 필요가 없다
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("1200");
        assertThat(itemAllocationIds(settlementId)).containsExactlyInAnyOrder(held, other);
        assertThat(excludedAllocationIds(settlementId)).containsExactly(held);

        payoutService.payDue();

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(paidAmount(settlementId)).isEqualByComparingTo("1200");
        assertThat(allocationStatus(other)).isEqualTo("SETTLED");
        assertThat(allocationStatus(held)).isEqualTo("VOID");
    }

    @Test
    @DisplayName("지급 전에 환불이 실패하면 배분은 BATCHED로 돌아가고 같은 정산서로 지급된다")
    void refundFailedBeforePayoutPaysAllocationInSameSettlement() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");           // 창작자 몫 800
        UUID other = allocate(UUID.randomUUID(), creatorId, "1500");    // 창작자 몫 1200
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());

        release("FAILED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("BATCHED"))
            .andExpect(jsonPath("$.holds[0].active").value(false));

        assertThat(allocationStatus(held)).isEqualTo("BATCHED");
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("2000");
        assertThat(excludedAllocationIds(settlementId)).isEmpty();

        payoutService.payDue();

        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");
        assertThat(paidAmount(settlementId)).isEqualByComparingTo("2000");
        assertThat(allocationStatus(held)).isEqualTo("SETTLED");
        assertThat(allocationStatus(other)).isEqualTo("SETTLED");
    }

    @Test
    @DisplayName("정산서에 들어간 적 없는 배분은 환불이 실패하면 CALCULATED로 돌아가고 다음 월 정산서 생성 때 들어간다")
    void refundFailedReturnsUnbatchedAllocationToSettlementTarget() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());

        release("FAILED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("CALCULATED"));

        UUID settlementId = createSettlement();

        assertThat(allocationStatus(held)).isEqualTo("BATCHED");
        assertThat(itemAllocationIds(settlementId)).containsExactly(held);
        assertThat(excludedAllocationIds(settlementId)).isEmpty();
    }

    @Test
    @DisplayName("한 정산서에 보류가 둘이면 서로 영향을 주지 않고 결과가 따로 반영된다")
    void twoHoldsInOneSettlementAreResolvedSeparately() throws Exception {
        UUID otherOrderItem = UUID.randomUUID();
        UUID otherRefund = UUID.randomUUID();
        UUID first = allocate(orderItemId, creatorId, "1000");          // 창작자 몫 800
        UUID second = allocate(otherOrderItem, creatorId, "1500");      // 창작자 몫 1200
        allocate(UUID.randomUUID(), creatorId, "2000");                 // 창작자 몫 1600
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());
        send(PATH, holdBody(otherOrderItem, paymentId, otherRefund)).andExpect(status().isCreated());
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("1600");

        release("SUCCEEDED").andExpect(status().isOk());

        assertThat(allocationStatus(first)).isEqualTo("VOID");
        assertThat(allocationStatus(second)).isEqualTo("HELD");
        assertThat(settlementStatus(settlementId)).isEqualTo("READY");
        assertThat(totalAmount(settlementId)).isEqualByComparingTo("1600");
        assertThat(excludedAllocationIds(settlementId)).containsExactlyInAnyOrder(first, second);

        send(PATH + "/release", releaseBody(otherOrderItem, otherRefund, "FAILED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("BATCHED"));

        assertThat(totalAmount(settlementId)).isEqualByComparingTo("2800");
        assertThat(excludedAllocationIds(settlementId)).containsExactly(first);
    }

    @Test
    @DisplayName("배분을 빼고 지급한 뒤에 환불이 성공하면 배분은 VOID가 된다")
    void refundSucceededAfterPayoutVoidsAllocation() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");
        allocate(UUID.randomUUID(), creatorId, "1500");
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());
        payoutService.payDue();
        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");

        release("SUCCEEDED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("VOID"));

        assertThat(allocationStatus(held)).isEqualTo("VOID");
        assertThat(paidAmount(settlementId)).isEqualByComparingTo("1200");
    }

    @Test
    @DisplayName("배분을 빼고 지급한 뒤에 환불이 실패하면 409 REFUND_FAILED_AFTER_PAYOUT이고 보류가 그대로다")
    void rejectsRefundFailedAfterPayout() throws Exception {
        UUID held = allocate(orderItemId, creatorId, "1000");
        allocate(UUID.randomUUID(), creatorId, "1500");
        UUID settlementId = readySettlement();
        hold().andExpect(status().isCreated());
        payoutService.payDue();
        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");

        release("FAILED")
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("REFUND_FAILED_AFTER_PAYOUT"));

        assertThat(allocationStatus(held)).isEqualTo("HELD");
        assertThat(holdRow(held).get("is_active")).isEqualTo(true);
        assertThat(excludedAllocationIds(settlementId)).containsExactly(held);
    }

    @Test
    @DisplayName("환불 결과를 다시 보내면 바꾸지 않고 지금 상태를 돌려준다")
    void releasingTwiceChangesNothing() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());
        release("SUCCEEDED").andExpect(status().isOk());
        Object releasedAt = holdRow(allocationId).get("released_at");

        release("SUCCEEDED")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("VOID"))
            .andExpect(jsonPath("$.holds[0].active").value(false));

        assertThat(holdRow(allocationId).get("released_at")).isEqualTo(releasedAt);
    }

    @Test
    @DisplayName("환불이 거절된 뒤 같은 환불로 다시 요청하면 201이고, 풀렸던 보류를 다시 건다")
    void reholdsAfterRefundFailed() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());
        release("FAILED").andExpect(status().isOk());

        hold()
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("HELD"))
            .andExpect(jsonPath("$.holds[0].active").value(true));

        assertThat(countHolds(allocationId)).isEqualTo(1);
        assertThat(holdRow(allocationId).get("is_active")).isEqualTo(true);
        assertThat(holdRow(allocationId).get("released_at")).isNull();
        assertThat(allocationStatus(allocationId)).isEqualTo("HELD");
    }

    @Test
    @DisplayName("거절된 뒤 다시 요청했는데 앞선 거절이 늦게 도착하면 보류를 풀지 않는다")
    void lateRejectionDoesNotReleaseHoldOfNewRequest() throws Exception {
        Instant requested = Instant.parse("2026-12-03T04:00:00Z");
        Instant rejected = Instant.parse("2026-12-03T04:30:00Z");
        Instant requestedAgain = Instant.parse("2026-12-03T05:00:00Z");
        UUID allocationId = allocate(orderItemId, creatorId, "1000");

        // 일어난 순서는 요청 → 거절 → 다시 요청인데, 거절이 가장 늦게 도착했다
        holdAt(requested).andExpect(status().isCreated());
        holdAt(requestedAgain)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].active").value(true));
        releaseAt("FAILED", rejected)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("HELD"))
            .andExpect(jsonPath("$.holds[0].active").value(true));

        assertThat(allocationStatus(allocationId)).isEqualTo("HELD");
        assertThat(holdRow(allocationId).get("is_active")).isEqualTo(true);
        assertThat(holdRow(allocationId).get("released_at")).isNull();

        // 다시 요청한 환불의 결과는 반영된다
        releaseAt("SUCCEEDED", requestedAgain.plusSeconds(600))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("VOID"))
            .andExpect(jsonPath("$.holds[0].active").value(false));
    }

    @Test
    @DisplayName("거절된 뒤에 앞선 환불 요청이 다시 도착해도 보류를 다시 걸지 않는다")
    void lateRequestDoesNotReholdAfterRejection() throws Exception {
        Instant requested = Instant.parse("2026-12-03T04:00:00Z");
        Instant rejected = Instant.parse("2026-12-03T04:30:00Z");
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        holdAt(requested).andExpect(status().isCreated());
        releaseAt("FAILED", rejected).andExpect(status().isOk());

        holdAt(requested)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("CALCULATED"))
            .andExpect(jsonPath("$.holds[0].active").value(false));

        assertThat(allocationStatus(allocationId)).isEqualTo("CALCULATED");
        assertThat(holdRow(allocationId).get("is_active")).isEqualTo(false);
    }

    @Test
    @DisplayName("환불이 끝난 배분에 같은 환불로 다시 요청하면 200이고 배분은 VOID 그대로다")
    void holdAfterRefundSucceededChangesNothing() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());
        release("SUCCEEDED").andExpect(status().isOk());

        hold()
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.holds[0].allocationStatus").value("VOID"))
            .andExpect(jsonPath("$.holds[0].active").value(false));

        assertThat(allocationStatus(allocationId)).isEqualTo("VOID");
    }

    @Test
    @DisplayName("지급이 끝난 배분은 409 REFUND_HOLD_NOT_ALLOWED이고 보류가 생기지 않는다")
    void rejectsHoldingPaidAllocation() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        UUID settlementId = readySettlement();
        payoutService.payDue();
        assertThat(settlementStatus(settlementId)).isEqualTo("PAID");

        hold()
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("REFUND_HOLD_NOT_ALLOWED"));

        assertThat(allocationStatus(allocationId)).isEqualTo("SETTLED");
        assertThat(countHolds(allocationId)).isZero();
    }

    @Test
    @DisplayName("지급 중인 정산서에 든 배분은 409 REFUND_HOLD_NOT_ALLOWED이고 배분·정산서가 그대로다")
    void rejectsHoldingAllocationInProcessingSettlement() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        UUID settlementId = readySettlement();
        payoutGateway.setMode(Mode.FAIL);       // 이체가 실패하면 정산서는 PROCESSING에 남는다
        payoutService.payDue();
        assertThat(settlementStatus(settlementId)).isEqualTo("PROCESSING");

        hold()
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("REFUND_HOLD_NOT_ALLOWED"));

        assertThat(allocationStatus(allocationId)).isEqualTo("BATCHED");
        assertThat(settlementStatus(settlementId)).isEqualTo("PROCESSING");
        assertThat(countHolds(allocationId)).isZero();
    }

    @Test
    @DisplayName("다른 환불로 이미 보류 중인 배분은 409 REFUND_HOLD_NOT_ALLOWED")
    void rejectsHoldingByAnotherRefund() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");
        hold().andExpect(status().isCreated());

        send(PATH, holdBody(orderItemId, paymentId, UUID.randomUUID()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("REFUND_HOLD_NOT_ALLOWED"));

        assertThat(countHolds(allocationId)).isEqualTo(1);
    }

    @Test
    @DisplayName("배분이 없는 주문 항목은 404 ALLOCATION_NOT_FOUND")
    void rejectsUnknownOrderItem() throws Exception {
        hold()
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("ALLOCATION_NOT_FOUND"));
        release("SUCCEEDED")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("ALLOCATION_NOT_FOUND"));
    }

    @Test
    @DisplayName("보류를 건 적 없는 환불의 결과는 404 REFUND_HOLD_NOT_FOUND이고 배분은 그대로다")
    void rejectsReleasingWithoutHold() throws Exception {
        UUID allocationId = allocate(orderItemId, creatorId, "1000");

        release("SUCCEEDED")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("REFUND_HOLD_NOT_FOUND"));

        assertThat(allocationStatus(allocationId)).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("필수 값이 없으면 400 VALIDATION_FAILED, 환불 결과가 모르는 값이면 400")
    void rejectsInvalidRequests() throws Exception {
        send(PATH, "{}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        send(PATH + "/release", "{\"orderItemId\": \"" + orderItemId + "\", \"refundId\": \"" + refundId + "\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        // 발생 시각이 없다
        send(PATH, "{\"orderItemId\": \"" + orderItemId + "\", \"paymentId\": \"" + paymentId + "\", \"refundId\": \"" + refundId + "\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        send(PATH + "/release", "{\"orderItemId\": \"" + orderItemId + "\", \"refundId\": \"" + refundId + "\", \"refundResult\": \"FAILED\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        send(PATH + "/release", releaseBody(orderItemId, refundId, "CANCELLED"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("OpenAPI 문서에 환불 보류 API 두 개가 나온다")
    void exposesOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['" + PATH + "'].post.operationId").value("createRefundHold"))
            .andExpect(jsonPath("$.paths['" + PATH + "/release'].post.operationId").value("releaseRefundHold"));
    }

    // 11월 배분 한 건을 만든다
    private UUID allocate(UUID orderItem, UUID creator, String basisAmount) {
        return allocationCommandService.create(new CreateAllocationCommand(
            orderItem, creator, RevenueSourceType.RENTAL_SALE, new BigDecimal(basisAmount), NOVEMBER))
            .allocation().id();
    }

    // 월 정산서 생성을 실행하고 이 테스트 창작자의 정산서 식별자를 돌려준다. 이번 실행이 손대지 않았으면 null
    private UUID createSettlement() {
        return monthlySettlementService.createDrafts(PERIOD).stream()
            .filter(info -> info.creatorId().equals(creatorId))
            .map(MonthlySettlementInfo::id)
            .findFirst()
            .orElse(null);
    }

    // 만들고 확정까지 한다(READY)
    private UUID readySettlement() {
        UUID settlementId = createSettlement();
        monthlySettlementService.confirm(settlementId);
        return settlementId;
    }

    private ResultActions hold() throws Exception {
        return send(PATH, holdBody(orderItemId, paymentId, refundId));
    }

    private ResultActions holdAt(Instant occurredAt) throws Exception {
        return send(PATH, holdBody(orderItemId, paymentId, refundId, occurredAt));
    }

    private ResultActions release(String refundResult) throws Exception {
        return send(PATH + "/release", releaseBody(orderItemId, refundId, refundResult));
    }

    private ResultActions releaseAt(String refundResult, Instant occurredAt) throws Exception {
        return send(PATH + "/release", releaseBody(orderItemId, refundId, refundResult, occurredAt));
    }

    private Instant nextEventTime() {
        return FIRST_EVENT.plusSeconds(60 * eventCount.getAndIncrement());
    }

    private String holdBody(UUID orderItem, UUID payment, UUID refund) {
        return holdBody(orderItem, payment, refund, nextEventTime());
    }

    private String holdBody(UUID orderItem, UUID payment, UUID refund, Instant occurredAt) {
        return "{\"orderItemId\": \"" + orderItem + "\", \"paymentId\": \"" + payment + "\", \"refundId\": \"" + refund
            + "\", \"occurredAt\": \"" + occurredAt + "\"}";
    }

    private String releaseBody(UUID orderItem, UUID refund, String refundResult) {
        return releaseBody(orderItem, refund, refundResult, nextEventTime());
    }

    private String releaseBody(UUID orderItem, UUID refund, String refundResult, Instant occurredAt) {
        return "{\"orderItemId\": \"" + orderItem + "\", \"refundId\": \"" + refund + "\", \"refundResult\": \"" + refundResult
            + "\", \"occurredAt\": \"" + occurredAt + "\"}";
    }

    private ResultActions send(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Map<String, Object> holdRow(UUID allocationId) {
        return jdbcTemplate.queryForMap("SELECT * FROM payout_hold WHERE allocation_id = ?", allocationId);
    }

    private int countHolds(UUID allocationId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM payout_hold WHERE allocation_id = ?", Integer.class, allocationId);
    }

    private int countPayoutRequests(UUID settlementId) {
        return jdbcTemplate.queryForObject(
            "SELECT count(*) FROM payout_request WHERE monthly_settlement_id = ?", Integer.class, settlementId);
    }

    private String allocationStatus(UUID allocationId) {
        return jdbcTemplate.queryForObject("SELECT status FROM allocation WHERE id = ?", String.class, allocationId);
    }

    private String settlementStatus(UUID settlementId) {
        return jdbcTemplate.queryForObject("SELECT status FROM monthly_settlement WHERE id = ?", String.class, settlementId);
    }

    private BigDecimal totalAmount(UUID settlementId) {
        return jdbcTemplate.queryForObject("SELECT total_amount FROM monthly_settlement WHERE id = ?", BigDecimal.class, settlementId);
    }

    // 지급에서 제외한 항목의 배분
    private List<UUID> excludedAllocationIds(UUID settlementId) {
        return jdbcTemplate.queryForList(
            "SELECT allocation_id FROM monthly_settlement_item WHERE monthly_settlement_id = ? AND excluded", UUID.class, settlementId);
    }

    // 원장에 적힌 지급액
    private BigDecimal paidAmount(UUID settlementId) {
        return jdbcTemplate.queryForObject(
            "SELECT signed_amount FROM payout_entry WHERE monthly_settlement_id = ?", BigDecimal.class, settlementId);
    }

    private List<UUID> itemAllocationIds(UUID settlementId) {
        return jdbcTemplate.queryForList(
            "SELECT allocation_id FROM monthly_settlement_item WHERE monthly_settlement_id = ?", UUID.class, settlementId);
    }
}
