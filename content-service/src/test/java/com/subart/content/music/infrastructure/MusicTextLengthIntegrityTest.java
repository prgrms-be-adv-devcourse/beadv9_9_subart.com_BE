package com.subart.content.music.infrastructure;

import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicTrack;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 글자 수의 한도가 자바와 DB에서 같은지 본다. 애플리케이션을 거치지 않고 SQL을 직접 보낸다.
// 숫자를 적지 않고 도메인의 상수를 쓴다. 한도까지는 받고 한 글자 더 길면 거부해야 하므로, 한쪽만 바꾸면 실패한다.
// 엔터티의 length가 컬럼과 달라도 ddl-auto=validate는 알려 주지 않는다.
// Docker가 떠 있어야 한다. 테스트마다 넣은 데이터는 되돌린다(@Transactional).
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicTextLengthIntegrityTest {

    // 목 데이터: 아티스트 하나, 트랙 하나, 크레딧 하나
    private static final long ARTIST = 101L;
    private static final long TRACK = 201L;
    private static final long CREDIT = 301L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertArtistAndTrack() {
        jdbcTemplate.update("insert into music_artist (id, owner_creator_id, name, created_at, updated_at)"
            + " values (" + ARTIST + ", 1, '새벽 라디오', now(), now())");
        jdbcTemplate.update("insert into music_track (id, owner_creator_id, primary_artist_id, title, genre_id, ai_disclosure, status, created_at, updated_at)"
            + " values (" + TRACK + ", 1, " + ARTIST + ", '첫차', 3, 'NOT_DECLARED', 'DRAFT', now(), now())");
        jdbcTemplate.update("insert into music_track_credit (id, track_id, role, display_name, sort_order)"
            + " values (" + CREDIT + ", " + TRACK + ", 'COMPOSER', '한새벽', 0)");
    }

    // ---- 아티스트

    @Test
    @DisplayName("활동명은 한도까지 받는다")
    void acceptsLongestArtistName() {
        String name = "가".repeat(MusicArtist.MAX_NAME_LENGTH);

        assertEquals(1, jdbcTemplate.update("update music_artist set name = ? where id = " + ARTIST, name));
    }

    @Test
    @DisplayName("활동명이 한도보다 한 글자 길면 거부한다")
    void rejectsTooLongArtistName() {
        String name = "가".repeat(MusicArtist.MAX_NAME_LENGTH + 1);

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_artist set name = ? where id = " + ARTIST, name));
    }

    // ---- 트랙

    @Test
    @DisplayName("제목은 한도까지 받는다")
    void acceptsLongestTitle() {
        String title = "가".repeat(MusicTrack.MAX_TITLE_LENGTH);

        assertEquals(1, jdbcTemplate.update("update music_track set title = ? where id = " + TRACK, title));
    }

    @Test
    @DisplayName("제목이 한도보다 한 글자 길면 거부한다")
    void rejectsTooLongTitle() {
        String title = "가".repeat(MusicTrack.MAX_TITLE_LENGTH + 1);

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set title = ? where id = " + TRACK, title));
    }

    @Test
    @DisplayName("언어 태그는 한도까지 받는다")
    void acceptsLongestLanguage() {
        String language = "a".repeat(MusicTrack.MAX_LANGUAGE_LENGTH);

        assertEquals(1, jdbcTemplate.update("update music_track set language = ? where id = " + TRACK, language));
    }

    @Test
    @DisplayName("언어 태그가 한도보다 한 글자 길면 거부한다")
    void rejectsTooLongLanguage() {
        String language = "a".repeat(MusicTrack.MAX_LANGUAGE_LENGTH + 1);

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set language = ? where id = " + TRACK, language));
    }

    @Test
    @DisplayName("가사는 한도까지 받는다")
    void acceptsLongestLyrics() {
        String lyrics = "가".repeat(MusicTrack.MAX_LYRICS_LENGTH);

        assertEquals(1, jdbcTemplate.update("update music_track set lyrics = ? where id = " + TRACK, lyrics));
    }

    @Test
    @DisplayName("가사가 한도보다 한 글자 길면 거부한다")
    void rejectsTooLongLyrics() {
        String lyrics = "가".repeat(MusicTrack.MAX_LYRICS_LENGTH + 1);

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set lyrics = ? where id = " + TRACK, lyrics));
    }

    // ---- 크레딧

    @Test
    @DisplayName("크레딧의 표기 이름은 한도까지 받는다")
    void acceptsLongestCreditName() {
        String displayName = "가".repeat(MusicTrack.MAX_CREDIT_NAME_LENGTH);

        assertEquals(1, jdbcTemplate.update("update music_track_credit set display_name = ? where id = " + CREDIT, displayName));
    }

    @Test
    @DisplayName("크레딧의 표기 이름이 한도보다 한 글자 길면 거부한다")
    void rejectsTooLongCreditName() {
        String displayName = "가".repeat(MusicTrack.MAX_CREDIT_NAME_LENGTH + 1);

        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track_credit set display_name = ? where id = " + CREDIT, displayName));
    }
}
