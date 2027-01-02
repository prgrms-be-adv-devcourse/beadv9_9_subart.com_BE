package com.subart.content.novel.presentation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

// 주문이 부르는 회차 조회(GET /internal/contents/units)를 컨트롤러에서 DB까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 회차를 등록하는 API가 아직 없어서 SQL로 넣는다. 테스트마다 넣은 데이터는 되돌린다(@Transactional).
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelUnitInternalApiTest {

    // 목 데이터: 창작자 7의 작품. 시즌 1은 1화까지 무료이고 시즌 2는 무료 회차가 없다
    private static final long SEASON_1 = 201L;
    private static final long SEASON_2 = 202L;
    private static final long FREE = 301L;          // 시즌 1의 1화. 공개, 가격 500원
    private static final long ON_SALE = 302L;       // 시즌 1의 2화. 공개, 가격 700원
    private static final long DRAFT = 303L;         // 시즌 1의 3화. 작성 중, 가격 700원
    private static final long NOT_EXIST = 999_999L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void insertUnits() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.update("insert into novel_series (id, owner_creator_id, title, genre_id, serialization_status, created_at, updated_at)"
            + " values (101, 7, '달빛 여관', 1, 'ONGOING', now(), now())");
        jdbcTemplate.update("insert into novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)"
            + " values (201, 101, 1, 1, now(), now()), (202, 101, 2, 0, now(), now())");
        insertUnit(FREE, SEASON_1, 1, "500");
        insertUnit(ON_SALE, SEASON_1, 2, "700");
        insertUnit(DRAFT, SEASON_1, 3, "700");
        changeStatus(FREE, "PUBLISHED");
        changeStatus(ON_SALE, "PUBLISHED");
    }

    // ---- 팔고 있는 회차

    @Test
    @DisplayName("공개된 유료 회차는 팔고 있다고 답하고 창작자, 가격, 대여 시간을 함께 준다")
    void returnsUnitOnSale() throws Exception {
        MockHttpServletResponse response = find("unitIds=302");
        JsonNode units = json(response);

        assertEquals(200, response.getStatus());
        assertEquals(1, units.size());
        assertEquals(302, units.get(0).get("unitId").asLong());
        assertEquals(7, units.get(0).get("creatorId").asLong());
        assertEquals(0, new BigDecimal("700").compareTo(units.get(0).get("price").decimalValue()));
        assertEquals(259_200, units.get(0).get("durationSeconds").asLong());
        assertTrue(units.get(0).get("onSale").asBoolean());
    }

    @Test
    @DisplayName("무료 범위는 시즌마다 다르다. 무료 회차가 없는 시즌은 1화도 판다")
    void sellsFirstEpisodeOfSeasonWithoutFreeUnits() throws Exception {
        insertUnit(305L, SEASON_2, 1, "700");
        changeStatus(305L, "PUBLISHED");

        assertTrue(json(find("unitIds=305")).get(0).get("onSale").asBoolean());
    }

    // ---- 팔지 않는 회차

    @Test
    @DisplayName("무료 회차는 공개됐어도 팔지 않는다. 가격은 유료가 되면 받을 값으로 답한다")
    void doesNotSellFreeUnit() throws Exception {
        JsonNode unit = json(find("unitIds=301")).get(0);

        assertFalse(unit.get("onSale").asBoolean());
        assertEquals(0, new BigDecimal("500").compareTo(unit.get("price").decimalValue()));
    }

    @Test
    @DisplayName("무료 범위를 늘리면 팔던 회차도 팔지 않는다. 가격은 그대로다")
    void stopsSellingWhenFreeRangeGrows() throws Exception {
        jdbcTemplate.update("update novel_season set free_through_episode_no = 2 where id = " + SEASON_1);

        JsonNode unit = json(find("unitIds=302")).get(0);

        assertFalse(unit.get("onSale").asBoolean());
        assertEquals(0, new BigDecimal("700").compareTo(unit.get("price").decimalValue()));
    }

    @Test
    @DisplayName("작성 중인 회차는 팔지 않는다")
    void doesNotSellDraft() throws Exception {
        assertFalse(json(find("unitIds=303")).get(0).get("onSale").asBoolean());
    }

    @Test
    @DisplayName("작가가 내린 회차는 팔지 않는다")
    void doesNotSellHiddenUnit() throws Exception {
        changeStatus(ON_SALE, "HIDDEN");

        assertFalse(json(find("unitIds=302")).get(0).get("onSale").asBoolean());
    }

    @Test
    @DisplayName("관리자가 중단한 회차는 팔지 않는다")
    void doesNotSellTakenDownUnit() throws Exception {
        changeStatus(ON_SALE, "TAKEN_DOWN");

        assertFalse(json(find("unitIds=302")).get(0).get("onSale").asBoolean());
    }

    // ---- 여러 회차

    @Test
    @DisplayName("여러 회차를 한 번에 묻고, 없는 회차는 결과에서 빠진다")
    void skipsUnknownUnits() throws Exception {
        JsonNode units = json(find("unitIds=302&unitIds=999999&unitIds=301"));

        assertEquals(2, units.size());
        assertEquals(301, units.get(0).get("unitId").asLong());
        assertEquals(302, units.get(1).get("unitId").asLong());
    }

    @Test
    @DisplayName("모두 없는 회차면 오류가 아니라 빈 배열이다")
    void returnsEmptyArrayWhenNothingIsFound() throws Exception {
        MockHttpServletResponse response = find("unitIds=" + NOT_EXIST);

        assertEquals(200, response.getStatus());
        assertEquals("[]", response.getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("같은 회차를 두 번 물어도 한 번만 답한다")
    void returnsEachUnitOnce() throws Exception {
        assertEquals(1, json(find("unitIds=302&unitIds=302")).size());
    }

    // ---- 잘못된 요청

    @Test
    @DisplayName("회차를 50개까지 물을 수 있다")
    void acceptsFiftyUnits() throws Exception {
        assertEquals(200, find("unitIds=302" + "&unitIds=302".repeat(49)).getStatus());
    }

    @Test
    @DisplayName("회차가 50개를 넘으면 400 VALIDATION_FAILED")
    void rejectsMoreThanFiftyUnits() throws Exception {
        assertProblem(400, "VALIDATION_FAILED", find("unitIds=302" + "&unitIds=302".repeat(50)));
    }

    @Test
    @DisplayName("회차를 하나도 적지 않으면 400 VALIDATION_FAILED")
    void rejectsEmptyUnitIds() throws Exception {
        assertProblem(400, "VALIDATION_FAILED", find("unitIds="));
    }

    @Test
    @DisplayName("unitIds가 없으면 400 BAD_REQUEST")
    void rejectsMissingUnitIds() throws Exception {
        assertProblem(400, "BAD_REQUEST", find(""));
    }

    @Test
    @DisplayName("회차 id가 숫자가 아니면 400 BAD_REQUEST")
    void rejectsNonNumericUnitId() throws Exception {
        assertProblem(400, "BAD_REQUEST", find("unitIds=abc"));
    }

    // ---- 조회 실패

    @Test
    @DisplayName("조회하다 오류가 나면 일부만 답하지 않고 요청 전체를 500으로 답한다")
    void failsWholeRequestWhenLookupFails() throws Exception {
        jdbcTemplate.execute("alter table novel_season rename to novel_season_broken");    // 테스트가 끝나면 되돌아온다

        assertProblem(500, "INTERNAL_ERROR", find("unitIds=301&unitIds=302"));
    }

    private MockHttpServletResponse find(String query) throws Exception {
        return mockMvc.perform(get("/internal/contents/units?" + query)).andReturn().getResponse();
    }

    private JsonNode json(MockHttpServletResponse response) throws Exception {
        return jsonMapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
    }

    private void assertProblem(int status, String code, MockHttpServletResponse response) throws Exception {
        assertEquals(status, response.getStatus());
        assertEquals(code, json(response).get("code").asString());
    }

    // 회차를 작성 중(DRAFT)으로 넣고 원고 버전을 하나 붙인다. 버전의 id는 회차의 id에 1000을 더한 값이다.
    private void insertUnit(long id, long seasonId, int episodeNo, String price) {
        jdbcTemplate.update("insert into novel_unit (id, season_id, episode_no, title, rental_price_amount, status, created_at, updated_at)"
            + " values (?, ?, ?, '달빛 여관', ?, 'DRAFT', now(), now())", id, seasonId, episodeNo, new BigDecimal(price));
        jdbcTemplate.update("insert into novel_unit_version (id, unit_id, version_no, source_object_key, source_checksum_sha256, source_size_bytes,"
            + " epub_version, inspector_version, character_count, ai_disclosure, created_at)"
            + " values (?, ?, 1, 'novel/epub/' || gen_random_uuid() || '.epub', repeat('a', 64), 2048, '3.0', '1', 5200, 'NOT_DECLARED', now())",
            id + 1000, id);
    }

    // 공개한 적이 있는 상태(PUBLISHED, HIDDEN, TAKEN_DOWN)로 바꾼다. 이 상태들은 공개 버전과 공개 시각이 있어야 한다.
    private void changeStatus(long unitId, String status) {
        jdbcTemplate.update("update novel_unit set status = ?, published_version_id = ?, published_at = now() where id = ?",
            status, unitId + 1000, unitId);
    }
}
