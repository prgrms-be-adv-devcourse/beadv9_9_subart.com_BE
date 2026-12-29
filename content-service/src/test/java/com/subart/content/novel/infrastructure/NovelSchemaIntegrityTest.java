package com.subart.content.novel.infrastructure;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 소설 테이블의 규칙을 DB가 스스로 지키는지 본다. 애플리케이션을 거치지 않고 SQL을 직접 보낸다.
// Docker가 떠 있어야 한다. 테스트마다 넣은 데이터는 되돌린다(@Transactional).
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelSchemaIntegrityTest {

    // 목 데이터: 시리즈 하나, 시즌 1 하나, 회차 둘과 회차마다 버전 하나
    private static final String SERIES = "0193e7d2-2001-7000-8000-000000000001";
    private static final String SEASON_1 = "0193e7d2-2101-7000-8000-000000000001";
    private static final String SEASON_2 = "0193e7d2-2102-7000-8000-000000000002";
    private static final String UNIT_1 = "0193e7d2-2201-7000-8000-000000000001";
    private static final String UNIT_2 = "0193e7d2-2202-7000-8000-000000000002";
    private static final String UNIT_3 = "0193e7d2-2203-7000-8000-000000000003";
    private static final String VERSION_1 = "0193e7d2-2301-7000-8000-000000000001";   // UNIT_1의 버전
    private static final String VERSION_2 = "0193e7d2-2302-7000-8000-000000000002";   // UNIT_2의 버전
    private static final String VERSION_3 = "0193e7d2-2303-7000-8000-000000000003";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertSeriesAndUnits() {
        jdbcTemplate.update("insert into novel_series (id, owner_creator_id, title, genre_code, serialization_status, created_at, updated_at)"
            + " values ('" + SERIES + "', gen_random_uuid(), '달빛 여관', 'fantasy', 'ONGOING', now(), now())");
        insertSeason(SEASON_1, 1, 1);
        insertUnit(UNIT_1, SEASON_1, 1, "첫 손님");
        insertUnit(UNIT_2, SEASON_1, 2, "두 번째 밤");
        insertVersion(VERSION_1, UNIT_1, 1);
        insertVersion(VERSION_2, UNIT_2, 1);
    }

    // ---- 장르와 태그의 처음 목록

    @Test
    @DisplayName("장르 13개가 표시 순서대로 들어 있다")
    void seedsGenres() {
        List<String> codes = jdbcTemplate.queryForList("select code from novel_genre where is_active order by sort_order", String.class);

        assertEquals(List.of("fantasy", "modern_fantasy", "martial_arts", "romance", "romance_fantasy", "bl", "mystery_thriller",
            "sf", "horror", "drama", "historical", "light_novel", "etc"), codes);
    }

    @Test
    @DisplayName("태그 20개가 표시 순서대로 들어 있다")
    void seedsTags() {
        List<String> codes = jdbcTemplate.queryForList("select code from novel_tag where is_active order by sort_order", String.class);

        assertEquals(List.of("regression", "possession", "reincarnation", "isekai", "hunter", "academy", "game_system",
            "overpowered", "growth", "revenge", "survival", "war", "court", "contract_marriage", "office", "school",
            "childcare", "healing", "comedy", "detective"), codes);
    }

    // ---- 시리즈의 장르와 태그

    @Test
    @DisplayName("목록에 없는 장르는 시리즈에 넣지 못한다")
    void rejectsUnknownGenre() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_series set genre_code = 'no_such_genre' where id = '" + SERIES + "'"));
    }

    @Test
    @DisplayName("목록에 있는 태그는 시리즈에 붙일 수 있다")
    void acceptsRegisteredTag() {
        int inserted = jdbcTemplate.update("insert into novel_series_tag (series_id, tag_code) values ('" + SERIES + "', 'regression')");

        assertEquals(1, inserted);
    }

    @Test
    @DisplayName("목록에 없는 태그는 시리즈에 붙이지 못한다")
    void rejectsUnknownTag() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_series_tag (series_id, tag_code) values ('" + SERIES + "', 'no_such_tag')"));
    }

    @Test
    @DisplayName("같은 태그를 한 시리즈에 두 번 붙이지 못한다")
    void rejectsSameTagTwice() {
        jdbcTemplate.update("insert into novel_series_tag (series_id, tag_code) values ('" + SERIES + "', 'regression')");

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_series_tag (series_id, tag_code) values ('" + SERIES + "', 'regression')"));
    }

    // ---- 시즌

    @Test
    @DisplayName("한 시리즈에 같은 시즌 번호를 두 번 쓰지 못한다")
    void rejectsDuplicateSeasonNo() {
        assertThrows(DataIntegrityViolationException.class, () -> insertSeason(SEASON_2, 1, 1));
    }

    @Test
    @DisplayName("시즌 1은 무료 회차를 0으로 두지 못한다")
    void rejectsFirstSeasonWithoutFreeEpisode() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_season set free_through_episode_no = 0 where id = '" + SEASON_1 + "'"));
    }

    @Test
    @DisplayName("시즌 2는 무료 회차를 0으로 둘 수 있다")
    void acceptsLaterSeasonWithoutFreeEpisode() {
        insertSeason(SEASON_2, 2, 0);

        assertEquals(2, jdbcTemplate.queryForObject("select count(*) from novel_season where series_id = '" + SERIES + "'", Integer.class));
    }

    // ---- 회차 번호

    @Test
    @DisplayName("한 시즌에 같은 회차 번호를 두 번 쓰지 못한다")
    void rejectsDuplicateEpisodeNo() {
        assertThrows(DataIntegrityViolationException.class, () -> insertUnit(UNIT_3, SEASON_1, 1, "같은 번호"));
    }

    @Test
    @DisplayName("다른 시즌에서는 같은 회차 번호를 쓸 수 있다")
    void acceptsSameEpisodeNoInOtherSeason() {
        insertSeason(SEASON_2, 2, 0);
        insertUnit(UNIT_3, SEASON_2, 1, "새 시즌의 1화");

        assertEquals(2, jdbcTemplate.queryForObject("select count(*) from novel_unit where episode_no = 1", Integer.class));
    }

    // ---- 회차의 공개 버전과 상태

    @Test
    @DisplayName("회차의 공개 버전으로 그 회차의 버전을 가리킬 수 있다")
    void acceptsOwnVersion() {
        int updated = jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_version_id = '" + VERSION_1 + "', published_at = now()"
            + " where id = '" + UNIT_1 + "'");

        assertEquals(1, updated);
    }

    @Test
    @DisplayName("회차의 공개 버전으로 다른 회차의 버전을 가리키면 거부한다")
    void rejectsVersionOfOtherUnit() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_version_id = '" + VERSION_2 + "', published_at = now()"
                + " where id = '" + UNIT_1 + "'"));
    }

    @Test
    @DisplayName("공개 버전 없이 공개 상태로 바꾸면 거부한다")
    void rejectsPublishedWithoutVersion() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_at = now() where id = '" + UNIT_1 + "'"));
    }

    @Test
    @DisplayName("공개 시각 없이 예약 상태로 바꾸면 거부한다")
    void rejectsScheduledWithoutPublishAt() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'SCHEDULED', published_version_id = '" + VERSION_1 + "' where id = '" + UNIT_1 + "'"));
    }

    // ---- 대여 가격

    @Test
    @DisplayName("100원과 1,000원은 받는다")
    void acceptsBoundaryPrices() {
        updatePrice(UNIT_1, "100");
        updatePrice(UNIT_2, "1000");

        assertEquals(2, jdbcTemplate.queryForObject("select count(*) from novel_unit where rental_price_amount is not null", Integer.class));
    }

    @Test
    @DisplayName("99원은 거부한다")
    void rejectsBelowFloor() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "99"));
    }

    @Test
    @DisplayName("1,001원은 거부한다")
    void rejectsAboveCeiling() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "1001"));
    }

    @Test
    @DisplayName("100.5원은 거부한다")
    void rejectsFraction() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "100.5"));
    }

    // ---- 회차 버전

    @Test
    @DisplayName("한 회차에 같은 버전 번호를 두 번 쓰지 못한다")
    void rejectsDuplicateVersionNo() {
        assertThrows(DataIntegrityViolationException.class, () -> insertVersion(VERSION_3, UNIT_1, 1));
    }

    // ---- 변경 이력

    @Test
    @DisplayName("작가가 시리즈를 고친 이력을 남길 수 있다")
    void acceptsCreatorHistory() {
        int inserted = jdbcTemplate.update("insert into novel_change_history (id, target_type, target_id, action, after_data, actor_type, actor_user_id, correlation_id, occurred_at)"
            + " values (gen_random_uuid(), 'SERIES', '" + SERIES + "', 'UPDATED', '{\"title\": \"달빛 여관 2\"}'::jsonb, 'CREATOR', gen_random_uuid(), gen_random_uuid(), now())");

        assertEquals(1, inserted);
    }

    @Test
    @DisplayName("관리자가 한 일을 이유 없이 남기면 거부한다")
    void rejectsAdminHistoryWithoutReason() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_change_history (id, target_type, target_id, action, after_data, actor_type, actor_user_id, correlation_id, occurred_at)"
                + " values (gen_random_uuid(), 'UNIT', '" + UNIT_1 + "', 'TAKEN_DOWN', '{\"status\": \"TAKEN_DOWN\"}'::jsonb, 'ADMIN', gen_random_uuid(), gen_random_uuid(), now())"));
    }

    @Test
    @DisplayName("대상의 id와 코드를 함께 적으면 거부한다")
    void rejectsHistoryWithIdAndCode() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_change_history (id, target_type, target_id, target_code, action, after_data, actor_type, actor_user_id, correlation_id, occurred_at)"
                + " values (gen_random_uuid(), 'GENRE', '" + SERIES + "', 'fantasy', 'UPDATED', '{\"display_name\": \"판타지\"}'::jsonb, 'ADMIN', gen_random_uuid(), gen_random_uuid(), now())"));
    }

    // ---- 목 데이터 넣기

    private void insertSeason(String id, int seasonNo, int freeThroughEpisodeNo) {
        jdbcTemplate.update("insert into novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)"
            + " values ('" + id + "', '" + SERIES + "', ?, ?, now(), now())", seasonNo, freeThroughEpisodeNo);
    }

    // 회차는 공개 버전이 없는 DRAFT로 넣는다.
    private void insertUnit(String id, String seasonId, int episodeNo, String title) {
        jdbcTemplate.update("insert into novel_unit (id, season_id, episode_no, title, status, created_at, updated_at)"
            + " values ('" + id + "', '" + seasonId + "', ?, '" + title + "', 'DRAFT', now(), now())", episodeNo);
    }

    // 파일 키는 버전마다 달라야 하므로 버전 id를 넣는다. 해시는 16진수 64자면 된다.
    private void insertVersion(String id, String unitId, int versionNo) {
        jdbcTemplate.update("insert into novel_unit_version (id, unit_id, version_no, source_object_key, source_checksum_sha256, source_size_bytes,"
            + " epub_version, inspector_version, character_count, ai_disclosure, created_at)"
            + " values ('" + id + "', '" + unitId + "', ?, 'novel/units/" + unitId + "/" + id + ".epub', repeat('a', 64), 2048,"
            + " '3.0', '1', 5200, 'NOT_DECLARED', now())", versionNo);
    }

    private void updatePrice(String unitId, String amount) {
        jdbcTemplate.update("update novel_unit set rental_price_amount = ? where id = '" + unitId + "'", new BigDecimal(amount));
    }
}
