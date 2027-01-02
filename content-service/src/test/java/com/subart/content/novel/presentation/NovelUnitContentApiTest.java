package com.subart.content.novel.presentation;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

// 본문 읽기(GET /units/{unitId}/content)를 컨트롤러에서 DB와 원고 폴더까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 원고 폴더는 임시 폴더다. 회차를 등록하고 원고를 올리는 API가 아직 없어서 SQL과 파일로 넣는다.
// - 처음 보낸 시각이 실제로 커밋됐는지 봐야 해서 테스트를 트랜잭션으로 감싸지 않는다. 테스트마다 열람 자격을 지우고 다시 넣는다.
//
// 목 데이터는 docker/postgres/sample/novel-units.sql과 같은 번호다. 창작자 7의 '달빛 여관', 시즌 1은 1화까지 무료다.
//   9001  1화  공개, 무료            9002  2화  공개, 700원          9003  3화  공개, 500원
//   9004  4화  관리자가 중단         9005  5화  작가가 내림          9006  6화  작성 중
// 회원 43은 회차 9002를 대여했고(이용권 8001), 회원 44는 대여하지 않았다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelUnitContentApiTest {

    private static final byte[] FREE_EPUB = "1화 첫 손님의 원고".getBytes(StandardCharsets.UTF_8);
    private static final byte[] PAID_EPUB = "2화 두 번째 밤의 원고".getBytes(StandardCharsets.UTF_8);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @TempDir
    static Path storageDir;

    @DynamicPropertySource
    static void useTempStorage(DynamicPropertyRegistry registry) {
        registry.add("content.novel.storage.local-dir", () -> storageDir.toString());
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void insertUnitsAndRental() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        Files.createDirectories(storageDir.resolve("novel/epub"));
        Files.write(storageDir.resolve("novel/epub/sample-9001.epub"), FREE_EPUB);
        Files.write(storageDir.resolve("novel/epub/sample-9002.epub"), PAID_EPUB);

        jdbcTemplate.update("delete from novel_reading_eligibility");
        jdbcTemplate.update("insert into novel_series (id, owner_creator_id, title, genre_id, serialization_status, created_at, updated_at)"
            + " values (9001, 7, '달빛 여관', 1, 'ONGOING', now(), now()) on conflict do nothing");
        jdbcTemplate.update("insert into novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)"
            + " values (9001, 9001, 1, 1, now(), now()) on conflict do nothing");
        insertUnit(9001, 1, 500);
        insertUnit(9002, 2, 700);
        insertUnit(9003, 3, 500);
        insertUnit(9004, 4, 700);
        insertUnit(9005, 5, 700);
        insertUnit(9006, 6, 700);
        changeStatus(9001, "PUBLISHED");
        changeStatus(9002, "PUBLISHED");
        changeStatus(9003, "PUBLISHED");
        changeStatus(9004, "TAKEN_DOWN");
        changeStatus(9005, "HIDDEN");

        // 회원 43이 1시간 전에 회차 9002를 72시간 대여했다
        insertRental(8001, 43, 9002, "now() - interval '1 hour'", "now() + interval '71 hours'");
    }

    // ---- 무료 회차

    @Test
    @DisplayName("무료 회차는 로그인하지 않아도 넣어 둔 EPUB을 그대로 받는다")
    void sendsFreeUnitWithoutLogin() throws Exception {
        MockHttpServletResponse response = read(9001, null);

        assertEquals(200, response.getStatus());
        assertArrayEquals(FREE_EPUB, response.getContentAsByteArray());
        assertEquals("application/epub+zip", response.getContentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals("10001", response.getHeader("Unit-Version-Id"));
    }

    @Test
    @DisplayName("무료 회차는 대여하지 않은 회원도 받는다")
    void sendsFreeUnitToMemberWithoutRental() throws Exception {
        assertEquals(200, read(9001, "44").getStatus());
    }

    // ---- 유료 회차를 대여한 회원

    @Test
    @DisplayName("대여한 회원 43은 유료 회차의 EPUB을 받고, 처음 보낸 시각이 남는다")
    void sendsPaidUnitToRenterAndRecordsFirstDelivery() throws Exception {
        MockHttpServletResponse response = read(9002, "43");

        assertEquals(200, response.getStatus());
        assertArrayEquals(PAID_EPUB, response.getContentAsByteArray());
        assertEquals("application/epub+zip", response.getContentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals("10002", response.getHeader("Unit-Version-Id"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001"
            + " and first_delivered_at between now() - interval '1 minute' and now()"));
    }

    @Test
    @DisplayName("다시 받아도 처음 보낸 시각은 그대로다")
    void keepsFirstDeliveryTimeOnSecondRead() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set first_delivered_at = '2026-12-31T06:30:00Z' where rental_entitlement_id = 8001");

        assertEquals(200, read(9002, "43").getStatus());

        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001"
            + " and first_delivered_at = '2026-12-31T06:30:00Z'"));
    }

    @Test
    @DisplayName("이미 받은 적이 있는 대여로 다시 읽을 때는 자격 행을 잠그지 않는다. 다른 트랜잭션이 그 행을 잠그고 있어도 기다리지 않는다")
    void doesNotLockWhenAlreadyDelivered() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set first_delivered_at = '2026-12-31T06:30:00Z' where rental_entitlement_id = 8001");

        MockHttpServletResponse response = transactionTemplate.execute(status -> {
            jdbcTemplate.queryForList("select id from novel_reading_eligibility where rental_entitlement_id = 8001 for update");

            return CompletableFuture.supplyAsync(() -> readUnchecked(9002, "43")).orTimeout(10, TimeUnit.SECONDS).join();
        });

        assertEquals(200, response.getStatus());
    }

    @Test
    @DisplayName("처음 받는 요청이 동시에 오면 앞 요청이 끝나기를 기다리고, 앞 요청이 적은 처음 보낸 시각을 덮어쓰지 않는다")
    void doesNotOverwriteFirstDeliveryTimeOfConcurrentRead() throws Exception {
        // 앞 요청의 역할: 자격 행을 잠그고 처음 보낸 시각을 적는다. 뒤 요청이 그 행을 기다리는 것을 본 뒤에 커밋한다
        CompletableFuture<MockHttpServletResponse> second = transactionTemplate.execute(status -> {
            jdbcTemplate.queryForList("select id from novel_reading_eligibility where rental_entitlement_id = 8001 for update");
            jdbcTemplate.update("update novel_reading_eligibility set first_delivered_at = '2026-12-31T06:30:00Z' where rental_entitlement_id = 8001");

            CompletableFuture<MockHttpServletResponse> waiting = CompletableFuture.supplyAsync(() -> readUnchecked(9002, "43"));
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertEquals(1, count("select count(*) from pg_stat_activity where wait_event_type = 'Lock' and query like '%novel_reading_eligibility%'")));
            return waiting;
        });

        assertEquals(200, second.get(10, TimeUnit.SECONDS).getStatus());
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001"
            + " and first_delivered_at = '2026-12-31T06:30:00Z'"));
    }

    @Test
    @DisplayName("처음 받으려고 기다리는 사이에 환불하려고 열람을 멈추면, 잠근 뒤의 상태를 보고 403 RENTAL_SUSPENDED로 답한다")
    void rejectsWhenSuspendedWhileWaitingForLock() throws Exception {
        // 환불 쪽의 역할: 자격 행을 잠그고 열람을 멈춘다. 읽는 요청이 그 행을 기다리는 것을 본 뒤에 커밋한다
        CompletableFuture<MockHttpServletResponse> reading = transactionTemplate.execute(status -> {
            jdbcTemplate.queryForList("select id from novel_reading_eligibility where rental_entitlement_id = 8001 for update");
            jdbcTemplate.update("update novel_reading_eligibility set status = 'SUSPENDED', suspended_at = now() where rental_entitlement_id = 8001");

            CompletableFuture<MockHttpServletResponse> waiting = CompletableFuture.supplyAsync(() -> readUnchecked(9002, "43"));
            Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertEquals(1, count("select count(*) from pg_stat_activity where wait_event_type = 'Lock' and query like '%novel_reading_eligibility%'")));
            return waiting;
        });

        assertProblem(403, "RENTAL_SUSPENDED", reading.get(10, TimeUnit.SECONDS));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    @Test
    @DisplayName("대여 기간이 끝난 뒤 다시 대여했으면 새 대여로 읽고, 처음 보낸 시각도 새 대여에 남는다")
    void readsWithNewRentalAfterOldOneExpired() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set starts_at = now() - interval '100 hours', ends_at = now() - interval '28 hours'"
            + " where rental_entitlement_id = 8001");
        insertRental(8002, 43, 9002, "now() - interval '1 hour'", "now() + interval '71 hours'");

        assertEquals(200, read(9002, "43").getStatus());

        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8002 and first_delivered_at is not null"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    // ---- 유료 회차를 읽을 수 없는 요청

    @Test
    @DisplayName("유료 회차인데 memberId 헤더가 없으면 401 LOGIN_REQUIRED")
    void rejectsPaidUnitWithoutLogin() throws Exception {
        assertProblem(401, "LOGIN_REQUIRED", read(9002, null));
    }

    @Test
    @DisplayName("대여하지 않은 회원 44는 403 RENTAL_REQUIRED")
    void rejectsMemberWithoutRental() throws Exception {
        assertProblem(403, "RENTAL_REQUIRED", read(9002, "44"));
    }

    @Test
    @DisplayName("대여 기간이 끝나면 403 RENTAL_EXPIRED이고 처음 보낸 시각을 적지 않는다")
    void rejectsExpiredRental() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set starts_at = now() - interval '73 hours', ends_at = now() - interval '1 hour'"
            + " where rental_entitlement_id = 8001");

        assertProblem(403, "RENTAL_EXPIRED", read(9002, "43"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    @Test
    @DisplayName("대여 기간이 아직 시작하지 않았으면 403 RENTAL_NOT_STARTED이고 처음 보낸 시각을 적지 않는다")
    void rejectsRentalNotStartedYet() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set starts_at = now() + interval '1 hour', ends_at = now() + interval '73 hours'"
            + " where rental_entitlement_id = 8001");

        assertProblem(403, "RENTAL_NOT_STARTED", read(9002, "43"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    @Test
    @DisplayName("회수된 대여는 403 RENTAL_REQUIRED")
    void rejectsRevokedRental() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set status = 'REVOKED', revoked_at = now() where rental_entitlement_id = 8001");

        assertProblem(403, "RENTAL_REQUIRED", read(9002, "43"));
    }

    @Test
    @DisplayName("환불을 처리하느라 멈춘 대여는 403 RENTAL_SUSPENDED이고 처음 보낸 시각을 적지 않는다")
    void rejectsSuspendedRental() throws Exception {
        jdbcTemplate.update("update novel_reading_eligibility set status = 'SUSPENDED', suspended_at = now() where rental_entitlement_id = 8001");

        assertProblem(403, "RENTAL_SUSPENDED", read(9002, "43"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    @Test
    @DisplayName("2화를 대여한 것으로 3화를 읽을 수는 없다")
    void rejectsRentalOfOtherUnit() throws Exception {
        assertProblem(403, "RENTAL_REQUIRED", read(9003, "43"));
    }

    // ---- 보내지 않는 회차

    @Test
    @DisplayName("작가가 내린 회차는 대여 기간이 남은 회원에게도 404 UNIT_NOT_FOUND이고 처음 보낸 시각을 적지 않는다")
    void doesNotSendHiddenUnitToRenter() throws Exception {
        insertRental(8005, 43, 9005, "now() - interval '1 hour'", "now() + interval '71 hours'");

        assertProblem(404, "UNIT_NOT_FOUND", read(9005, "43"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8005 and first_delivered_at is null"));
    }

    @Test
    @DisplayName("관리자가 중단한 회차는 404 UNIT_NOT_FOUND")
    void doesNotSendTakenDownUnit() throws Exception {
        assertProblem(404, "UNIT_NOT_FOUND", read(9004, "43"));
    }

    @Test
    @DisplayName("작성 중인 회차는 404 UNIT_NOT_FOUND")
    void doesNotSendDraft() throws Exception {
        assertProblem(404, "UNIT_NOT_FOUND", read(9006, "43"));
    }

    @Test
    @DisplayName("없는 회차는 404 UNIT_NOT_FOUND")
    void rejectsUnknownUnit() throws Exception {
        assertProblem(404, "UNIT_NOT_FOUND", read(999_999, "43"));
    }

    // ---- 잘못된 요청과 서버의 문제

    @Test
    @DisplayName("회차 id가 숫자가 아니면 400 BAD_REQUEST")
    void rejectsNonNumericUnitId() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/units/abc/content").header("memberId", "43")).andReturn().getResponse();

        assertProblem(400, "BAD_REQUEST", response);
    }

    @Test
    @DisplayName("memberId 헤더가 숫자가 아니면 400 BAD_REQUEST")
    void rejectsNonNumericMemberId() throws Exception {
        assertProblem(400, "BAD_REQUEST", read(9002, "abc"));
    }

    @Test
    @DisplayName("원고 폴더에 파일이 없으면 500 INTERNAL_ERROR이고 처음 보낸 시각을 적지 않는다")
    void doesNotRecordFirstDeliveryWhenFileIsMissing() throws Exception {
        Files.delete(storageDir.resolve("novel/epub/sample-9002.epub"));

        assertProblem(500, "INTERNAL_ERROR", read(9002, "43"));
        assertEquals(1, count("select count(*) from novel_reading_eligibility where rental_entitlement_id = 8001 and first_delivered_at is null"));
    }

    // memberId가 null이면 헤더 없이 보낸다
    private MockHttpServletResponse read(long unitId, String memberId) throws Exception {
        if (memberId == null) {
            return mockMvc.perform(get("/units/" + unitId + "/content")).andReturn().getResponse();
        }
        return mockMvc.perform(get("/units/" + unitId + "/content").header("memberId", memberId)).andReturn().getResponse();
    }

    // 다른 스레드에서 부를 때 쓴다
    private MockHttpServletResponse readUnchecked(long unitId, String memberId) {
        try {
            return read(unitId, memberId);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void assertProblem(int status, String code, MockHttpServletResponse response) throws Exception {
        assertEquals(status, response.getStatus());
        assertEquals(code, jsonMapper.readTree(response.getContentAsString(StandardCharsets.UTF_8)).get("code").asString());
    }

    private int count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }

    // 회차를 작성 중(DRAFT)으로 넣고 원고 버전을 하나 붙인다. 버전의 id는 회차의 id에 1000을 더한 값이고, 파일 키는 novel/epub/sample-<회차>.epub이다.
    private void insertUnit(long id, int episodeNo, int price) {
        jdbcTemplate.update("insert into novel_unit (id, season_id, episode_no, title, rental_price_amount, status, created_at, updated_at)"
            + " values (?, 9001, ?, '달빛 여관', ?, 'DRAFT', now(), now()) on conflict do nothing", id, episodeNo, price);
        jdbcTemplate.update("insert into novel_unit_version (id, unit_id, version_no, source_object_key, source_checksum_sha256, source_size_bytes,"
            + " epub_version, inspector_version, character_count, ai_disclosure, created_at)"
            + " values (?, ?, 1, ?, repeat('a', 64), 2048, '3.0', '1', 5200, 'NOT_DECLARED', now()) on conflict do nothing",
            id + 1000, id, "novel/epub/sample-" + id + ".epub");
    }

    // 공개한 적이 있는 상태(PUBLISHED, HIDDEN, TAKEN_DOWN)로 바꾼다. 이 상태들은 공개 버전과 공개 시각이 있어야 한다.
    private void changeStatus(long unitId, String status) {
        jdbcTemplate.update("update novel_unit set status = ?, published_version_id = ?, published_at = now() where id = ?",
            status, unitId + 1000, unitId);
    }

    // 이용권 이벤트를 받아 생긴 열람 자격 한 줄. 시작과 끝은 SQL의 식으로 적는다.
    private void insertRental(long rentalEntitlementId, long userId, long unitId, String startsAt, String endsAt) {
        jdbcTemplate.update("insert into novel_reading_eligibility (rental_entitlement_id, user_id, unit_id, status, granted_at, starts_at, ends_at,"
            + " last_event_sequence, updated_at) values (?, ?, ?, 'ACTIVE', " + startsAt + ", " + startsAt + ", " + endsAt + ", 1, now())",
            rentalEntitlementId, userId, unitId);
    }
}
