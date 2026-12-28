package com.subart.content.music.infrastructure;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 가격의 규칙을 DB가 스스로 지키는지 본다. 애플리케이션을 거치지 않고 SQL을 직접 보낸다.
// Docker가 떠 있어야 한다. 테스트마다 넣은 데이터는 되돌린다(@Transactional).
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicTrackPriceIntegrityTest {

    // 목 데이터: 트랙 둘과 가격 하나씩
    private static final String ARTIST = "0193e7d2-5c10-7a42-9d3e-6b1f0a8c4e21";
    private static final String TRACK_1 = "0193e7d2-0001-7000-8000-000000000001";
    private static final String TRACK_2 = "0193e7d2-0002-7000-8000-000000000002";
    private static final String PRICE_1 = "0193e7d2-1001-7000-8000-000000000001";
    private static final String PRICE_2 = "0193e7d2-1002-7000-8000-000000000002";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertTracksAndPrices() {
        jdbcTemplate.update("insert into music_artist (id, owner_creator_id, name, created_at, updated_at)"
            + " values ('" + ARTIST + "', gen_random_uuid(), '새벽 라디오', now(), now())");
        insertTrack(TRACK_1, "첫차");
        insertTrack(TRACK_2, "막차");
        insertPrice(PRICE_1, TRACK_1, "1000");
        insertPrice(PRICE_2, TRACK_2, "2000");
    }

    // ---- 현재 가격

    @Test
    @DisplayName("트랙의 현재 가격으로 그 트랙의 가격을 가리킬 수 있다")
    void acceptsOwnPrice() {
        int updated = jdbcTemplate.update("update music_track set current_price_version_id = '" + PRICE_1 + "' where id = '" + TRACK_1 + "'");

        assertEquals(1, updated);
    }

    @Test
    @DisplayName("트랙의 현재 가격으로 다른 트랙의 가격을 가리키면 거부한다")
    void rejectsPriceOfOtherTrack() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set current_price_version_id = '" + PRICE_2 + "' where id = '" + TRACK_1 + "'"));
    }

    // ---- 금액

    @Test
    @DisplayName("100원과 1,000,000원은 받는다")
    void acceptsBoundaryAmounts() {
        insertPrice("0193e7d2-1003-7000-8000-000000000003", TRACK_1, "100");
        insertPrice("0193e7d2-1004-7000-8000-000000000004", TRACK_1, "1000000");

        assertEquals(3, jdbcTemplate.queryForObject("select count(*) from music_track_price_version where track_id = '" + TRACK_1 + "'", Integer.class));
    }

    @Test
    @DisplayName("99원은 거부한다")
    void rejectsBelowFloor() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice("0193e7d2-1003-7000-8000-000000000003", TRACK_1, "99"));
    }

    @Test
    @DisplayName("1,000,001원은 거부한다")
    void rejectsAboveCeiling() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice("0193e7d2-1003-7000-8000-000000000003", TRACK_1, "1000001"));
    }

    @Test
    @DisplayName("100.5원은 거부한다")
    void rejectsFraction() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice("0193e7d2-1003-7000-8000-000000000003", TRACK_1, "100.5"));
    }

    // ---- 고치기와 지우기

    @Test
    @DisplayName("가격 버전의 금액을 고치면 거부한다")
    void rejectsUpdate() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track_price_version set price_amount = 9999 where id = '" + PRICE_1 + "'"));
    }

    @Test
    @DisplayName("가격 버전을 지우면 거부한다")
    void rejectsDelete() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("delete from music_track_price_version where id = '" + PRICE_1 + "'"));
    }

    // ---- 목 데이터 넣기

    private void insertTrack(String id, String title) {
        jdbcTemplate.update("insert into music_track (id, owner_creator_id, primary_artist_id, title, ai_disclosure, status, created_at, updated_at)"
            + " values ('" + id + "', gen_random_uuid(), '" + ARTIST + "', '" + title + "', 'NOT_DECLARED', 'DRAFT', now(), now())");
    }

    // 시행 시각은 넣을 때마다 달라야 하므로 clock_timestamp()를 쓴다. now()는 한 트랜잭션 안에서 늘 같은 값이다.
    private void insertPrice(String id, String trackId, String amount) {
        jdbcTemplate.update("insert into music_track_price_version (id, track_id, price_amount, currency, policy_version_id, effective_at, created_by_creator_id)"
            + " values ('" + id + "', '" + trackId + "', ?, 'KRW', gen_random_uuid(), clock_timestamp(), gen_random_uuid())", new BigDecimal(amount));
    }
}
