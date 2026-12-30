package com.subart.content.music.presentation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

// GET /music/genres를 컨트롤러에서 DB까지 이어서 본다. 장르는 마이그레이션이 넣은 15개를 쓴다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 테스트마다 트랜잭션을 되돌린다. 테스트 안에서 바꾼 장르가 다른 테스트에 남지 않는다.
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicGenreApiTest {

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
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("활성 장르를 표시 순서대로, 감싸지 않은 배열로 돌려준다")
    void returnsActiveGenresInDisplayOrder() throws Exception {
        JsonNode body = getGenres();

        assertThat(body.isArray()).isTrue();
        assertThat(codes(body)).containsExactly(
                "indie_rock", "indie_pop", "folk", "rock", "pop", "ballad", "rnb_soul", "hiphop",
                "electronic", "ambient", "jazz", "classical", "gugak", "ost", "etc");
    }

    @Test
    @DisplayName("항목은 id, code, name, sortOrder만 갖는다")
    void exposesIdCodeNameAndSortOrder() throws Exception {
        JsonNode first = getGenres().get(0);

        assertThat(first.propertyNames()).containsExactlyInAnyOrder("id", "code", "name", "sortOrder");
        assertThat(first.get("id").asLong()).isEqualTo(1L);
        assertThat(first.get("code").asString()).isEqualTo("indie_rock");
        assertThat(first.get("name").asString()).isEqualTo("인디 록");
        assertThat(first.get("sortOrder").asInt()).isEqualTo(10);
    }

    @Test
    @DisplayName("꺼 둔 장르는 빠진다")
    void excludesInactiveGenres() throws Exception {
        jdbcTemplate.update("update music_genre set is_active = false where code = 'jazz'");

        assertThat(codes(getGenres())).hasSize(14).doesNotContain("jazz");
    }

    @Test
    @DisplayName("표시 순서를 바꾸면 그 순서로 나온다")
    void followsSortOrder() throws Exception {
        jdbcTemplate.update("update music_genre set sort_order = 5 where code = 'etc'");

        assertThat(codes(getGenres()).get(0)).isEqualTo("etc");
    }

    @Test
    @DisplayName("활성 장르가 없으면 빈 배열이다")
    void returnsEmptyArrayWhenNothingIsActive() throws Exception {
        jdbcTemplate.update("update music_genre set is_active = false");

        JsonNode body = getGenres();

        assertThat(body.isArray()).isTrue();
        assertThat(body).isEmpty();
    }

    private JsonNode getGenres() throws Exception {
        String json = mockMvc.perform(get("/music/genres"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return jsonMapper.readTree(json);
    }

    private List<String> codes(JsonNode body) {
        List<String> codes = new ArrayList<>();
        body.forEach(genre -> codes.add(genre.get("code").asString()));
        return codes;
    }
}
