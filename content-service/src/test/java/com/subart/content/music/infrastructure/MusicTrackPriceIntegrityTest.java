package com.subart.content.music.infrastructure;

import com.subart.content.music.domain.Money;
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
// 하한과 상한은 숫자로 적지 않고 Money의 상수를 쓴다. 자바와 DB 가운데 한쪽만 바꾸면 실패한다.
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
    private static final long ARTIST = 101L;
    private static final long TRACK_1 = 201L;
    private static final long TRACK_2 = 202L;
    private static final long PRICE_1 = 301L;
    private static final long PRICE_2 = 302L;
    private static final long PRICE_3 = 303L;
    private static final long PRICE_4 = 304L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertTracksAndPrices() {
        jdbcTemplate.update("insert into music_artist (id, owner_creator_id, name, created_at, updated_at)"
            + " values (" + ARTIST + ", 1, '새벽 라디오', now(), now())");
        insertTrack(TRACK_1, "첫차");
        insertTrack(TRACK_2, "막차");
        insertPrice(PRICE_1, TRACK_1, "1000");
        insertPrice(PRICE_2, TRACK_2, "2000");
    }

    // ---- 현재 가격

    @Test
    @DisplayName("트랙의 현재 가격으로 그 트랙의 가격을 가리킬 수 있다")
    void acceptsOwnPrice() {
        int updated = jdbcTemplate.update("update music_track set current_price_version_id = " + PRICE_1 + " where id = " + TRACK_1);

        assertEquals(1, updated);
    }

    @Test
    @DisplayName("트랙의 현재 가격으로 다른 트랙의 가격을 가리키면 거부한다")
    void rejectsPriceOfOtherTrack() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set current_price_version_id = " + PRICE_2 + " where id = " + TRACK_1));
    }

    // ---- 금액

    @Test
    @DisplayName("하한과 상한 금액은 받는다")
    void acceptsBoundaryAmounts() {
        insertPrice(PRICE_3, TRACK_1, String.valueOf(Money.MIN_TRACK_PRICE));
        insertPrice(PRICE_4, TRACK_1, String.valueOf(Money.MAX_TRACK_PRICE));

        assertEquals(3, jdbcTemplate.queryForObject("select count(*) from music_track_price_version where track_id = " + TRACK_1, Integer.class));
    }

    @Test
    @DisplayName("하한보다 1원 적으면 거부한다")
    void rejectsBelowFloor() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice(PRICE_3, TRACK_1, String.valueOf(Money.MIN_TRACK_PRICE - 1)));
    }

    @Test
    @DisplayName("상한보다 1원 많으면 거부한다")
    void rejectsAboveCeiling() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice(PRICE_3, TRACK_1, String.valueOf(Money.MAX_TRACK_PRICE + 1)));
    }

    @Test
    @DisplayName("100.5원은 거부한다")
    void rejectsFraction() {
        assertThrows(DataIntegrityViolationException.class, () -> insertPrice(PRICE_3, TRACK_1, "100.5"));
    }

    // ---- 고치기와 지우기

    @Test
    @DisplayName("가격 버전의 금액을 고치면 거부한다")
    void rejectsUpdate() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track_price_version set price_amount = 9999 where id = " + PRICE_1));
    }

    @Test
    @DisplayName("가격 버전을 지우면 거부한다")
    void rejectsDelete() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("delete from music_track_price_version where id = " + PRICE_1));
    }

    // ---- 목 데이터 넣기

    private void insertTrack(long id, String title) {
        jdbcTemplate.update("insert into music_track (id, owner_creator_id, primary_artist_id, title, genre_id, ai_disclosure, status, created_at, updated_at)"
            + " values (" + id + ", 1, " + ARTIST + ", '" + title + "', 3, 'NOT_DECLARED', 'DRAFT', now(), now())");
    }

    // 시행 시각은 넣을 때마다 달라야 하므로 clock_timestamp()를 쓴다. now()는 한 트랜잭션 안에서 늘 같은 값이다.
    private void insertPrice(long id, long trackId, String amount) {
        jdbcTemplate.update("insert into music_track_price_version (id, track_id, price_amount, currency, policy_version_id, effective_at, created_by_creator_id)"
            + " values (" + id + ", " + trackId + ", ?, 'KRW', 1, clock_timestamp(), 1)", new BigDecimal(amount));
    }
}
