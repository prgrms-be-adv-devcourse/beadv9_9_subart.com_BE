package com.subart.content.novel.infrastructure;

import com.subart.common.money.NovelPriceLimits;
import com.subart.content.novel.domain.NovelTitleRule;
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
    private static final long CREATOR = 1L;
    private static final long FANTASY = 1L;         // 마이그레이션이 처음 넣는 장르
    private static final long REGRESSION = 1L;      // 마이그레이션이 처음 넣는 태그
    private static final long SERIES = 101L;
    private static final long SEASON_1 = 201L;
    private static final long SEASON_2 = 202L;
    private static final long UNIT_1 = 301L;
    private static final long UNIT_2 = 302L;
    private static final long UNIT_3 = 303L;
    private static final long VERSION_1 = 401L;   // UNIT_1의 버전
    private static final long VERSION_2 = 402L;   // UNIT_2의 버전
    private static final long VERSION_3 = 403L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertSeriesAndUnits() {
        jdbcTemplate.update("insert into novel_series (id, owner_creator_id, title, genre_id, serialization_status, created_at, updated_at)"
            + " values (" + SERIES + ", " + CREATOR + ", '달빛 여관', " + FANTASY + ", 'ONGOING', now(), now())");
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

    @Test
    @DisplayName("같은 코드의 장르를 두 번 넣지 못한다")
    void rejectsDuplicateGenreCode() {
        assertThrows(DataIntegrityViolationException.class, () -> insertGenre("fantasy", "새 판타지"));
    }

    @Test
    @DisplayName("시리즈가 쓰는 장르는 지우지 못한다")
    void rejectsDeletingUsedGenre() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("delete from novel_genre where id = " + FANTASY));
    }

    @Test
    @DisplayName("아무도 쓰지 않는 장르는 지울 수 있다")
    void deletesUnusedGenre() {
        insertGenre("cooking", "요리");

        assertEquals(1, jdbcTemplate.update("delete from novel_genre where code = 'cooking'"));
    }

    // ---- 시리즈의 제목, 장르, 태그

    @Test
    @DisplayName("작품 제목은 자바의 한도와 같은 길이까지 받고 한 글자 더 길면 거부한다")
    void limitsSeriesTitleLength() {
        assertEquals(1, jdbcTemplate.update("update novel_series set title = ? where id = " + SERIES, "가".repeat(NovelTitleRule.MAX_LENGTH)));

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_series set title = ? where id = " + SERIES, "가".repeat(NovelTitleRule.MAX_LENGTH + 1)));
    }

    @Test
    @DisplayName("대표 장르를 비우면 거부한다")
    void rejectsMissingGenre() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_series set genre_id = null where id = " + SERIES));
    }

    @Test
    @DisplayName("목록에 없는 장르는 시리즈에 넣지 못한다")
    void rejectsUnknownGenre() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_series set genre_id = 999 where id = " + SERIES));
    }

    @Test
    @DisplayName("목록에 있는 태그는 시리즈에 붙일 수 있다")
    void acceptsRegisteredTag() {
        int inserted = jdbcTemplate.update("insert into novel_series_tag (series_id, tag_id) values (" + SERIES + ", " + REGRESSION + ")");

        assertEquals(1, inserted);
    }

    @Test
    @DisplayName("목록에 없는 태그는 시리즈에 붙이지 못한다")
    void rejectsUnknownTag() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_series_tag (series_id, tag_id) values (" + SERIES + ", 999)"));
    }

    @Test
    @DisplayName("같은 태그를 한 시리즈에 두 번 붙이지 못한다")
    void rejectsSameTagTwice() {
        jdbcTemplate.update("insert into novel_series_tag (series_id, tag_id) values (" + SERIES + ", " + REGRESSION + ")");

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_series_tag (series_id, tag_id) values (" + SERIES + ", " + REGRESSION + ")"));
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
            jdbcTemplate.update("update novel_season set free_through_episode_no = 0 where id = " + SEASON_1));
    }

    @Test
    @DisplayName("시즌 2는 무료 회차를 0으로 둘 수 있다")
    void acceptsLaterSeasonWithoutFreeEpisode() {
        insertSeason(SEASON_2, 2, 0);

        assertEquals(2, jdbcTemplate.queryForObject("select count(*) from novel_season where series_id = " + SERIES, Integer.class));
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
        int updated = jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_version_id = " + VERSION_1 + ", published_at = now()"
            + " where id = " + UNIT_1);

        assertEquals(1, updated);
    }

    @Test
    @DisplayName("회차의 공개 버전으로 다른 회차의 버전을 가리키면 거부한다")
    void rejectsVersionOfOtherUnit() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_version_id = " + VERSION_2 + ", published_at = now()"
                + " where id = " + UNIT_1));
    }

    @Test
    @DisplayName("공개 버전 없이 공개 상태로 바꾸면 거부한다")
    void rejectsPublishedWithoutVersion() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'PUBLISHED', published_at = now() where id = " + UNIT_1));
    }

    @Test
    @DisplayName("예약 시각 없이 예약 상태로 바꾸면 거부한다")
    void rejectsScheduledWithoutScheduledAt() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set status = 'SCHEDULED', published_version_id = " + VERSION_1 + " where id = " + UNIT_1));
    }

    @Test
    @DisplayName("예약 중이 아니어도 예약했던 시각은 남길 수 있다")
    void keepsScheduledAtWithoutSchedule() {
        int updated = jdbcTemplate.update("update novel_unit set scheduled_at = now() where id = " + UNIT_1);

        assertEquals(1, updated);
    }

    // ---- 대여 가격. 한도는 NovelPriceLimits의 상수를 쓴다. 자바와 DB 가운데 한쪽만 바꾸면 실패한다

    @Test
    @DisplayName("가장 낮은 가격과 가장 높은 가격은 받는다")
    void acceptsBoundaryPrices() {
        updatePrice(UNIT_1, "" + NovelPriceLimits.MIN_RENTAL);
        updatePrice(UNIT_2, "" + NovelPriceLimits.MAX_RENTAL);

        assertEquals(1, jdbcTemplate.queryForObject("select count(*) from novel_unit where rental_price_amount = " + NovelPriceLimits.MIN_RENTAL, Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject("select count(*) from novel_unit where rental_price_amount = " + NovelPriceLimits.MAX_RENTAL, Integer.class));
    }

    @Test
    @DisplayName("0원은 거부한다. 무료 회차에도 가격을 적는다")
    void rejectsZeroPrice() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "0"));
    }

    @Test
    @DisplayName("가장 낮은 가격보다 1원 낮으면 거부한다")
    void rejectsBelowFloor() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "" + (NovelPriceLimits.MIN_RENTAL - 1)));
    }

    @Test
    @DisplayName("가장 높은 가격보다 1원 높으면 거부한다")
    void rejectsAboveCeiling() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "" + (NovelPriceLimits.MAX_RENTAL + 1)));
    }

    @Test
    @DisplayName("100.5원은 거부한다")
    void rejectsFraction() {
        assertThrows(DataIntegrityViolationException.class, () -> updatePrice(UNIT_1, "100.5"));
    }

    @Test
    @DisplayName("가격을 비우면 거부한다")
    void rejectsMissingPrice() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit set rental_price_amount = null where id = " + UNIT_1));
    }

    // ---- 회차 버전

    @Test
    @DisplayName("한 회차에 같은 버전 번호를 두 번 쓰지 못한다")
    void rejectsDuplicateVersionNo() {
        assertThrows(DataIntegrityViolationException.class, () -> insertVersion(VERSION_3, UNIT_1, 1));
    }

    @Test
    @DisplayName("글자가 없는 버전은 거부한다")
    void rejectsVersionWithoutCharacters() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update novel_unit_version set character_count = 0 where id = " + VERSION_1));
    }

    // ---- 변경 이력

    @Test
    @DisplayName("작가가 시리즈를 고친 이력을 남길 수 있다")
    void acceptsCreatorHistory() {
        int inserted = jdbcTemplate.update("insert into novel_change_history (target_type, target_id, action, after_data, actor_type, actor_user_id, correlation_id, occurred_at)"
            + " values ('SERIES', " + SERIES + ", 'UPDATED', '{\"title\": \"달빛 여관 2\"}'::jsonb, 'CREATOR', " + CREATOR + ", gen_random_uuid(), now())");

        assertEquals(1, inserted);
    }

    @Test
    @DisplayName("관리자가 한 일을 이유 없이 남기면 거부한다")
    void rejectsAdminHistoryWithoutReason() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_change_history (target_type, target_id, action, after_data, actor_type, actor_user_id, correlation_id, occurred_at)"
                + " values ('UNIT', " + UNIT_1 + ", 'TAKEN_DOWN', '{\"status\": \"TAKEN_DOWN\"}'::jsonb, 'ADMIN', 9, gen_random_uuid(), now())"));
    }

    @Test
    @DisplayName("대상의 id 없이 이력을 남기면 거부한다")
    void rejectsHistoryWithoutTargetId() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("insert into novel_change_history (target_type, action, after_data, actor_type, actor_user_id, reason, correlation_id, occurred_at)"
                + " values ('GENRE', 'UPDATED', '{\"display_name\": \"판타지\"}'::jsonb, 'ADMIN', 9, '이름 수정', gen_random_uuid(), now())"));
    }

    // ---- 목 데이터 넣기

    // id는 넣지 않는다. DB가 매긴다.
    private void insertGenre(String code, String displayName) {
        jdbcTemplate.update("insert into novel_genre (code, display_name, created_at, updated_at) values (?, ?, now(), now())", code, displayName);
    }

    private void insertSeason(long id, int seasonNo, int freeThroughEpisodeNo) {
        jdbcTemplate.update("insert into novel_season (id, series_id, season_no, free_through_episode_no, created_at, updated_at)"
            + " values (" + id + ", " + SERIES + ", ?, ?, now(), now())", seasonNo, freeThroughEpisodeNo);
    }

    // 회차는 공개 버전이 없는 DRAFT로 넣는다.
    private void insertUnit(long id, long seasonId, int episodeNo, String title) {
        jdbcTemplate.update("insert into novel_unit (id, season_id, episode_no, title, rental_price_amount, status, created_at, updated_at)"
            + " values (" + id + ", " + seasonId + ", ?, '" + title + "', 500, 'DRAFT', now(), now())", episodeNo);
    }

    // 파일 키는 버전마다 달라야 하므로 랜덤 문자열을 넣는다. 해시는 16진수 64자면 된다.
    private void insertVersion(long id, long unitId, int versionNo) {
        jdbcTemplate.update("insert into novel_unit_version (id, unit_id, version_no, source_object_key, source_checksum_sha256, source_size_bytes,"
            + " epub_version, inspector_version, character_count, ai_disclosure, created_at)"
            + " values (" + id + ", " + unitId + ", ?, 'novel/epub/' || gen_random_uuid() || '.epub', repeat('a', 64), 2048,"
            + " '3.0', '1', 5200, 'NOT_DECLARED', now())", versionNo);
    }

    private void updatePrice(long unitId, String amount) {
        jdbcTemplate.update("update novel_unit set rental_price_amount = ? where id = " + unitId, new BigDecimal(amount));
    }
}
