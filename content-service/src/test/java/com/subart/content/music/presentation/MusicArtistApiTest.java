package com.subart.content.music.presentation;

import com.subart.common.error.BusinessException;
import com.subart.content.common.application.CreatorVerifier;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicGenreCode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// 아티스트 등록, 수정, 조회를 컨트롤러에서 DB까지 이어서 본다. 장르는 마이그레이션이 넣은 15개를 쓴다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 테스트마다 트랜잭션을 되돌린다. 등록한 아티스트가 다른 테스트에 남지 않는다.
// - 창작자는 목 데이터다. user-service가 없으므로 창작자 확인 포트를 목으로 바꿔 아래 식별자로 답하게 한다.
@Testcontainers
@Transactional
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicArtistApiTest {

    // 목 데이터: 창작자
    private static final UUID CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final UUID OTHER_CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e88");
    private static final UUID NOT_A_CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e99");

    // 목 데이터: 요청 본문
    private static final String DAWN_RADIO = """
        {"name": "새벽 라디오", "bio": "늦은 밤에 듣기 좋은 포크를 만듭니다.", "genreCodes": ["folk", "indie_pop"]}""";
    private static final String NOON_RADIO = """
        {"name": "한낮 라디오"}""";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private MusicArtistRepository artistRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @MockitoBean
    private CreatorVerifier creatorVerifier;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        given(creatorVerifier.isCreator(any())).willReturn(true);
        given(creatorVerifier.isCreator(NOT_A_CREATOR)).willReturn(false);
    }

    // ---- 조회

    @Test
    @DisplayName("조회: 등록한 아티스트를 돌려준다. 장르는 코드 순서다")
    void getReturnsRegisteredArtist() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);
        reload();

        MockHttpServletResponse response = perform(get("/music/artists/{id}", artistId), null, null);
        JsonNode body = json(response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body.propertyNames()).containsExactlyInAnyOrder("id", "name", "bio", "profileImageKey", "genreCodes");
        assertThat(body.get("id").asString()).isEqualTo(artistId.toString());
        assertThat(body.get("name").asString()).isEqualTo("새벽 라디오");
        assertThat(body.get("bio").asString()).isEqualTo("늦은 밤에 듣기 좋은 포크를 만듭니다.");
        assertThat(body.get("profileImageKey").isNull()).isTrue();
        assertThat(strings(body.get("genreCodes"))).containsExactly("folk", "indie_pop");
    }

    @Test
    @DisplayName("조회: 로그인 헤더 없이 부를 수 있다")
    void getNeedsNoHeader() throws Exception {
        UUID artistId = register(CREATOR, NOON_RADIO);

        assertThat(perform(get("/music/artists/{id}", artistId), null, null).getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("조회: 없는 식별자면 404 ARTIST_NOT_FOUND")
    void getRejectsUnknownId() throws Exception {
        MockHttpServletResponse response = perform(get("/music/artists/{id}", UUID.randomUUID()), null, null);

        assertProblem(response, 404, "ARTIST_NOT_FOUND");
        assertThat(json(response).get("detail").asString()).isEqualTo("아티스트를 찾을 수 없습니다.");
    }

    @Test
    @DisplayName("조회: 식별자가 UUID가 아니면 400")
    void getRejectsMalformedId() throws Exception {
        assertProblem(perform(get("/music/artists/abc"), null, null), 400, "BAD_REQUEST");
    }

    // ---- 등록

    @Test
    @DisplayName("등록: 201과 Location을 돌려주고 요청한 창작자를 소유자로 저장한다")
    void createRegistersArtist() throws Exception {
        MockHttpServletResponse response = perform(post("/music/artists"), CREATOR, DAWN_RADIO);
        JsonNode body = json(response);
        String artistId = body.get("id").asString();

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getHeader("Location")).isEqualTo("/music/artists/" + artistId);
        assertThat(UUID.fromString(artistId).version()).isEqualTo(7);
        assertThat(body.get("name").asString()).isEqualTo("새벽 라디오");
        assertThat(strings(body.get("genreCodes"))).containsExactly("folk", "indie_pop");

        assertThat(ownerOf(UUID.fromString(artistId))).isEqualTo(CREATOR);
        assertThat(jdbcTemplate.queryForList(
            "select genre_code from music_artist_genre where artist_id = ? order by genre_code", String.class, UUID.fromString(artistId)))
            .containsExactly("folk", "indie_pop");
    }

    @Test
    @DisplayName("등록: 소개와 장르 없이 등록하면 bio는 null, genreCodes는 빈 배열이다")
    void createWithoutBioAndGenres() throws Exception {
        JsonNode body = json(perform(post("/music/artists"), CREATOR, NOON_RADIO));

        assertThat(body.get("bio").isNull()).isTrue();
        assertThat(body.get("genreCodes").isArray()).isTrue();
        assertThat(body.get("genreCodes")).isEmpty();
    }

    @Test
    @DisplayName("등록: creatorId 헤더가 없으면 401 LOGIN_REQUIRED")
    void createRejectsMissingHeader() throws Exception {
        assertProblem(perform(post("/music/artists"), null, DAWN_RADIO), 401, "LOGIN_REQUIRED");
        assertThat(countArtists()).isZero();
    }

    @Test
    @DisplayName("등록: 헤더 이름은 대소문자를 가리지 않는다")
    void createAcceptsHeaderInAnyCase() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(post("/music/artists")
                .header("CreatorId", CREATOR.toString())
                .contentType(MediaType.APPLICATION_JSON).content(NOON_RADIO))
            .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(201);
    }

    @Test
    @DisplayName("등록: 창작자가 아니면 403 CREATOR_REQUIRED")
    void createRejectsNonCreator() throws Exception {
        assertProblem(perform(post("/music/artists"), NOT_A_CREATOR, DAWN_RADIO), 403, "CREATOR_REQUIRED");
        assertThat(countArtists()).isZero();
    }

    @Test
    @DisplayName("등록: 같은 창작자의 같은 활동명은 409, 다른 창작자는 등록된다")
    void createRejectsDuplicatedNameOfSameCreator() throws Exception {
        register(CREATOR, DAWN_RADIO);

        assertProblem(perform(post("/music/artists"), CREATOR, DAWN_RADIO), 409, "ARTIST_NAME_DUPLICATED");
        assertThat(perform(post("/music/artists"), OTHER_CREATOR, DAWN_RADIO).getStatus()).isEqualTo(201);
    }

    @Test
    @DisplayName("등록: 활동명이 공백이면 400 VALIDATION_FAILED이고 errors에 name이 있다")
    void createRejectsBlankName() throws Exception {
        MockHttpServletResponse response = perform(post("/music/artists"), CREATOR, """
            {"name": "  "}""");

        assertProblem(response, 400, "VALIDATION_FAILED");
        assertThat(fields(json(response).get("errors"))).containsExactly("name");
    }

    @Test
    @DisplayName("등록: 활동명이 전각 공백뿐이어도 요청 검증이 400 VALIDATION_FAILED로 막는다")
    void createRejectsFullWidthBlankName() throws Exception {
        MockHttpServletResponse response = perform(post("/music/artists"), CREATOR, nameOnly("\\u3000"));

        assertProblem(response, 400, "VALIDATION_FAILED");
        assertThat(fields(json(response).get("errors"))).containsExactly("name");
        assertThat(countArtists()).isZero();
    }

    @Test
    @DisplayName("등록: 보이는 글자가 없는 활동명은 400 VALIDATION_FAILED이고 저장되지 않는다")
    void createRejectsInvisibleName() throws Exception {
        // 줄바꿈 없는 공백, 폭 없는 공백, 한글 채움 문자, 점자 빈칸, 섞은 것
        for (String name : List.of("\\u00A0", "\\u200B", "\\u3164", "\\u2800", "\\u200B\\u00A0\\u3164")) {
            assertRejectedField(perform(post("/music/artists"), CREATOR, nameOnly(name)), "name");
        }

        assertThat(countArtists()).isZero();
    }

    // PostgreSQL의 문자열은 NUL(U+0000)을 담지 못한다. 막지 않으면 저장하거나 조회할 때 실패해 500이 나간다
    @Test
    @DisplayName("등록: 활동명, 소개, 장르 코드에 NUL 문자가 있으면 400 VALIDATION_FAILED이고 저장되지 않는다")
    void createRejectsNul() throws Exception {
        assertRejectedField(perform(post("/music/artists"), CREATOR, nameOnly("새벽\\u0000라디오")), "name");
        assertRejectedField(perform(post("/music/artists"), CREATOR, """
            {"name": "새벽 라디오", "bio": "늦은 밤\\u0000"}"""), "bio");
        assertRejectedField(perform(post("/music/artists"), CREATOR, """
            {"name": "새벽 라디오", "genreCodes": ["rock", "fo\\u0000lk"]}"""), "genreCodes[1]");

        assertEquals(0, countArtists());
    }

    @Test
    @DisplayName("등록과 수정: 소개는 1,000자까지 받고 1,001자는 400이다")
    void limitsBioLength() throws Exception {
        UUID artistId = register(CREATOR, bioOnly("가".repeat(1000)));

        assertRejectedField(perform(post("/music/artists"), CREATOR, bioOnly("가".repeat(1001))), "bio");
        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, bioOnly("가".repeat(1001))), "bio");
    }

    @Test
    @DisplayName("등록과 수정이 줄바꿈이 든 소개를 똑같이 받는다")
    void createAndUpdateAcceptLineBreakInBio() throws Exception {
        UUID artistId = register(CREATOR, """
            {"name": "새벽 라디오", "bio": "첫 줄\\n둘째 줄"}""");

        MockHttpServletResponse updated = perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"bio": "셋째 줄\\r\\n넷째 줄"}""");

        assertEquals(200, updated.getStatus());
        assertEquals("셋째 줄\r\n넷째 줄", json(updated).get("bio").asString());
    }

    @Test
    @DisplayName("등록과 수정이 줄바꿈이 든 활동명을 똑같이 받는다")
    void createAndUpdateTreatLineBreakInNameAlike() throws Exception {
        MockHttpServletResponse created = perform(post("/music/artists"), CREATOR, nameOnly("새벽\\n라디오"));
        assertThat(created.getStatus()).isEqualTo(201);
        UUID artistId = UUID.fromString(json(created).get("id").asString());

        MockHttpServletResponse updated = perform(patch("/music/artists/{id}", artistId), CREATOR, nameOnly("한낮\\n라디오"));

        assertThat(updated.getStatus()).isEqualTo(200);
        assertThat(json(updated).get("name").asString()).isEqualTo("한낮\n라디오");
    }

    @Test
    @DisplayName("등록: 활동명은 100자까지 받고 101자는 400이다")
    void createLimitsNameLength() throws Exception {
        assertThat(perform(post("/music/artists"), CREATOR, nameOnly("가".repeat(100))).getStatus()).isEqualTo(201);
        assertProblem(perform(post("/music/artists"), CREATOR, nameOnly("나".repeat(101))), 400, "VALIDATION_FAILED");
    }

    @Test
    @DisplayName("등록: 장르가 4개면 400 VALIDATION_FAILED, 같은 코드가 두 번이면 400 ARTIST_GENRE_LIMIT_EXCEEDED")
    void createRejectsTooManyOrDuplicatedGenres() throws Exception {
        assertRejectedField(perform(post("/music/artists"), CREATOR, """
            {"name": "넷", "genreCodes": ["rock", "pop", "jazz", "folk"]}"""), "genreCodes");
        assertProblem(perform(post("/music/artists"), CREATOR, """
            {"name": "둘", "genreCodes": ["rock", "rock"]}"""), 400, "ARTIST_GENRE_LIMIT_EXCEEDED");
        assertThat(countArtists()).isZero();
    }

    @Test
    @DisplayName("등록: 없는 장르와 꺼 둔 장르는 400 GENRE_NOT_SELECTABLE, 형식이 틀린 코드는 400 VALIDATION_FAILED")
    void createRejectsUnselectableGenre() throws Exception {
        jdbcTemplate.update("update music_genre set is_active = false where code = 'jazz'");

        MockHttpServletResponse unknown = perform(post("/music/artists"), CREATOR, """
            {"name": "하나", "genreCodes": ["rock", "synthwave"]}""");
        assertProblem(unknown, 400, "GENRE_NOT_SELECTABLE");
        assertThat(json(unknown).get("detail").asString()).isEqualTo("고를 수 없는 장르입니다: synthwave");
        assertRejectedField(perform(post("/music/artists"), CREATOR, """
            {"name": "둘", "genreCodes": ["Rock!"]}"""), "genreCodes[0]");
        assertProblem(perform(post("/music/artists"), CREATOR, """
            {"name": "셋", "genreCodes": ["jazz"]}"""), 400, "GENRE_NOT_SELECTABLE");
    }

    @Test
    @DisplayName("등록: 본문이 JSON이 아니면 400")
    void createRejectsMalformedBody() throws Exception {
        assertProblem(perform(post("/music/artists"), CREATOR, "{name:"), 400, "BAD_REQUEST");
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 소유자가 보낸 활동명, 소개, 장르를 바꾼다")
    void updateChangesGivenFields() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        MockHttpServletResponse response = perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"name": "새벽 라디오 2", "bio": "새벽에 녹음한 곡을 올립니다.", "genreCodes": ["jazz", "folk"]}""");
        JsonNode body = json(response);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(body.get("id").asString()).isEqualTo(artistId.toString());
        assertThat(body.get("name").asString()).isEqualTo("새벽 라디오 2");
        assertThat(body.get("bio").asString()).isEqualTo("새벽에 녹음한 곡을 올립니다.");
        assertThat(strings(body.get("genreCodes"))).containsExactly("folk", "jazz");

        reload();
        assertThat(json(perform(get("/music/artists/{id}", artistId), null, null))).isEqualTo(body);
        assertThat(jdbcTemplate.queryForList(
            "select genre_code from music_artist_genre where artist_id = ? order by genre_code", String.class, artistId))
            .containsExactly("folk", "jazz");
        assertThat(ownerOf(artistId)).isEqualTo(CREATOR);
    }

    @Test
    @DisplayName("수정: 보내지 않은 항목은 그대로 둔다. 빈 본문이면 아무것도 바꾸지 않는다")
    void updateKeepsMissingFields() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        JsonNode bioOnly = json(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"bio": "소개만 바꿉니다."}"""));
        assertThat(bioOnly.get("name").asString()).isEqualTo("새벽 라디오");
        assertThat(bioOnly.get("bio").asString()).isEqualTo("소개만 바꿉니다.");
        assertThat(strings(bioOnly.get("genreCodes"))).containsExactly("folk", "indie_pop");

        MockHttpServletResponse empty = perform(patch("/music/artists/{id}", artistId), CREATOR, "{}");
        assertThat(empty.getStatus()).isEqualTo(200);
        assertThat(json(empty)).isEqualTo(bioOnly);
    }

    @Test
    @DisplayName("수정: 빈 배열을 보내면 장르를 모두 지운다")
    void updateClearsGenres() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        JsonNode body = json(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"genreCodes": []}"""));

        assertThat(body.get("genreCodes")).isEmpty();
        assertThat(jdbcTemplate.queryForObject(
            "select count(*) from music_artist_genre where artist_id = ?", Integer.class, artistId)).isZero();
    }

    @Test
    @DisplayName("수정: 소유자가 아니면 403 ARTIST_NOT_OWNED이고 바뀌지 않는다")
    void updateRejectsNonOwner() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        assertProblem(perform(patch("/music/artists/{id}", artistId), OTHER_CREATOR, NOON_RADIO), 403, "ARTIST_NOT_OWNED");

        reload();
        assertThat(json(perform(get("/music/artists/{id}", artistId), null, null)).get("name").asString()).isEqualTo("새벽 라디오");
    }

    @Test
    @DisplayName("수정: 헤더가 없으면 401, 없는 아티스트면 404")
    void updateRejectsMissingHeaderAndUnknownArtist() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        assertProblem(perform(patch("/music/artists/{id}", artistId), null, NOON_RADIO), 401, "LOGIN_REQUIRED");
        assertProblem(perform(patch("/music/artists/{id}", UUID.randomUUID()), CREATOR, NOON_RADIO), 404, "ARTIST_NOT_FOUND");
    }

    @Test
    @DisplayName("수정: 같은 창작자의 다른 아티스트가 쓰는 이름은 409, 지금 이름을 그대로 보내면 200")
    void updateRejectsNameOfAnotherArtist() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);
        register(CREATOR, NOON_RADIO);

        assertProblem(perform(patch("/music/artists/{id}", artistId), CREATOR, NOON_RADIO), 409, "ARTIST_NAME_DUPLICATED");
        assertThat(perform(patch("/music/artists/{id}", artistId), CREATOR, nameOnly("새벽 라디오")).getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("수정: 활동명이 공백이거나 장르가 4개면 400 VALIDATION_FAILED")
    void updateRejectsInvalidValues() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        MockHttpServletResponse blank = perform(patch("/music/artists/{id}", artistId), CREATOR, nameOnly("   "));
        assertProblem(blank, 400, "VALIDATION_FAILED");
        assertThat(fields(json(blank).get("errors"))).containsExactly("name");
        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"genreCodes": ["rock", "pop", "jazz", "folk"]}"""), "genreCodes");
    }

    @Test
    @DisplayName("수정: 활동명이 전각 공백뿐이면 등록과 똑같이 400 VALIDATION_FAILED이고, 함께 보낸 것도 저장하지 않는다")
    void updateRejectsFullWidthBlankName() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"name": "\\u3000", "bio": "바뀐 소개", "genreCodes": ["rock"]}"""), "name");

        entityManager.clear();
        assertThat(jdbcTemplate.queryForObject("select name from music_artist where id = ?", String.class, artistId)).isEqualTo("새벽 라디오");
        assertThat(jdbcTemplate.queryForObject("select bio from music_artist where id = ?", String.class, artistId))
            .isEqualTo("늦은 밤에 듣기 좋은 포크를 만듭니다.");
        assertThat(jdbcTemplate.queryForList(
            "select genre_code from music_artist_genre where artist_id = ? order by genre_code", String.class, artistId))
            .containsExactly("folk", "indie_pop");
    }

    @Test
    @DisplayName("수정: 보이는 글자가 없는 활동명은 400 VALIDATION_FAILED이고 이름이 그대로다")
    void updateRejectsInvisibleName() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        for (String name : List.of("\\u00A0", "\\u200B", "\\u3164", "\\u2800", "\\u200B\\u00A0\\u3164")) {
            assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, nameOnly(name)), "name");
        }

        entityManager.clear();
        assertThat(jdbcTemplate.queryForObject("select name from music_artist where id = ?", String.class, artistId)).isEqualTo("새벽 라디오");
    }

    @Test
    @DisplayName("수정: 활동명, 소개, 장르 코드에 NUL 문자가 있으면 400 VALIDATION_FAILED이고 바뀌지 않는다")
    void updateRejectsNul() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, nameOnly("한낮\\u0000라디오")), "name");
        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"bio": "바뀐 소개\\u0000"}"""), "bio");
        assertRejectedField(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"genreCodes": ["fo\\u0000lk"]}"""), "genreCodes[0]");

        entityManager.clear();
        assertEquals("새벽 라디오", jdbcTemplate.queryForObject("select name from music_artist where id = ?", String.class, artistId));
        assertEquals("늦은 밤에 듣기 좋은 포크를 만듭니다.",
            jdbcTemplate.queryForObject("select bio from music_artist where id = ?", String.class, artistId));
    }

    @Test
    @DisplayName("수정: 한 항목이라도 거절되면 함께 보낸 다른 항목도 바뀌지 않는다")
    void updateChangesNothingWhenRejected() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);

        assertProblem(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"name": "바뀐 이름", "bio": "바뀐 소개", "genreCodes": ["rock", "rock"]}"""), 400, "ARTIST_GENRE_LIMIT_EXCEEDED");

        entityManager.clear();      // 메모리에 남은 엔터티를 버린다. flush하지 않으므로 DB에는 요청이 남긴 것만 있다
        assertThat(jdbcTemplate.queryForObject("select name from music_artist where id = ?", String.class, artistId)).isEqualTo("새벽 라디오");
        assertThat(jdbcTemplate.queryForObject("select bio from music_artist where id = ?", String.class, artistId))
            .isEqualTo("늦은 밤에 듣기 좋은 포크를 만듭니다.");
        assertThat(jdbcTemplate.queryForList(
            "select genre_code from music_artist_genre where artist_id = ? order by genre_code", String.class, artistId))
            .containsExactly("folk", "indie_pop");
    }

    @Test
    @DisplayName("수정: 이미 붙은 장르는 꺼졌어도 둘 수 있고, 꺼 둔 장르를 새로 넣으면 400이다")
    void updateKeepsAttachedInactiveGenre() throws Exception {
        UUID artistId = register(CREATOR, """
            {"name": "재즈 밴드", "genreCodes": ["jazz"]}""");
        jdbcTemplate.update("update music_genre set is_active = false where code in ('jazz', 'etc')");

        JsonNode kept = json(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"genreCodes": ["jazz", "rock"]}"""));
        assertThat(strings(kept.get("genreCodes"))).containsExactly("jazz", "rock");

        assertProblem(perform(patch("/music/artists/{id}", artistId), CREATOR, """
            {"genreCodes": ["jazz", "etc"]}"""), 400, "GENRE_NOT_SELECTABLE");
    }

    // ---- 저장소

    @Test
    @DisplayName("저장소: 사전 확인을 지나쳐도 DB의 유일 조건이 같은 활동명을 막고 ARTIST_NAME_DUPLICATED로 알린다")
    void repositoryTranslatesUniqueViolation() {
        artistRepository.save(MusicArtist.create(CREATOR, "같은 이름", null, List.of()));

        assertThatThrownBy(() -> artistRepository.save(MusicArtist.create(CREATOR, "같은 이름", null, List.of())))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(MusicErrorCode.ARTIST_NAME_DUPLICATED));
    }

    @Test
    @DisplayName("저장소: 서비스의 확인을 지나쳐도 등록되지 않은 장르 코드는 DB의 외래 키가 막는다")
    void databaseRejectsUnknownGenre() {
        MusicArtist artist = MusicArtist.create(CREATOR, "없는 장르", null, List.of(new MusicGenreCode("synthwave")));

        assertThatThrownBy(() -> artistRepository.save(artist)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("DB: 코드를 거치지 않고 넣어도 같은 아티스트에 같은 장르를 두 번 넣을 수 없다")
    void databaseRejectsDuplicatedGenreRow() throws Exception {
        UUID artistId = register(CREATOR, DAWN_RADIO);       // folk, indie_pop

        assertThatThrownBy(() -> jdbcTemplate.update(
            "insert into music_artist_genre (artist_id, genre_code) values (?, 'folk')", artistId))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("DB: 코드를 거치지 않고 넣어도 활동명 없이는 넣을 수 없다")
    void databaseRejectsInvalidNameRow() {
        String insert = "insert into music_artist (id, owner_creator_id, name, created_at, updated_at) values (?, ?, ?, now(), now())";

        assertThatThrownBy(() -> jdbcTemplate.update(insert, UUID.randomUUID(), CREATOR, null))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("DB: 코드를 거치지 않고 넣어도 101자 활동명은 넣을 수 없다")
    void databaseRejectsTooLongNameRow() {
        String insert = "insert into music_artist (id, owner_creator_id, name, created_at, updated_at) values (?, ?, ?, now(), now())";

        assertThatThrownBy(() -> jdbcTemplate.update(insert, UUID.randomUUID(), CREATOR, "가".repeat(101)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("저장소: 코드가 소유 창작자를 바꾸더라도 DB에는 반영되지 않는다")
    void ownerColumnIsNeverUpdated() {
        MusicArtist artist = artistRepository.save(MusicArtist.create(CREATOR, "소유자 고정", null, List.of()));

        ReflectionTestUtils.setField(artist, "ownerCreatorId", OTHER_CREATOR);     // 불변식을 일부러 어긴다
        artist.rename("소유자 고정 2");
        artistRepository.save(artist);
        entityManager.clear();

        assertThat(ownerOf(artist.getId())).isEqualTo(CREATOR);
        assertThat(jdbcTemplate.queryForObject("select name from music_artist where id = ?", String.class, artist.getId()))
            .isEqualTo("소유자 고정 2");
    }

    // 요청을 보낸다. creatorId가 null이면 헤더를 넣지 않고, json이 null이면 본문을 넣지 않는다.
    private MockHttpServletResponse perform(MockHttpServletRequestBuilder request, UUID creatorId, String json) throws Exception {
        if (creatorId != null) {
            request.header("creatorId", creatorId.toString());
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request).andReturn().getResponse();
    }

    // 아티스트를 등록하고 식별자를 돌려준다.
    private UUID register(UUID creatorId, String json) throws Exception {
        MockHttpServletResponse response = perform(post("/music/artists"), creatorId, json);
        assertThat(response.getStatus()).isEqualTo(201);
        return UUID.fromString(json(response).get("id").asString());
    }

    // 다음 요청이 메모리의 엔터티가 아니라 DB에서 다시 읽게 한다.
    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private JsonNode json(MockHttpServletResponse response) throws Exception {
        return jsonMapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
    }

    private void assertProblem(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(json(response).get("code").asString()).isEqualTo(code);
    }

    // 요청 검증이 그 항목 하나를 거절했는지 본다.
    private void assertRejectedField(MockHttpServletResponse response, String field) throws Exception {
        assertProblem(response, 400, "VALIDATION_FAILED");
        assertEquals(List.of(field), fields(json(response).get("errors")));
    }

    private UUID ownerOf(UUID artistId) {
        return jdbcTemplate.queryForObject("select owner_creator_id from music_artist where id = ?", UUID.class, artistId);
    }

    private int countArtists() {
        return jdbcTemplate.queryForObject("select count(*) from music_artist", Integer.class);
    }

    private static String nameOnly(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

    private static String bioOnly(String bio) {
        return "{\"name\": \"새벽 라디오\", \"bio\": \"" + bio + "\"}";
    }

    private static List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asString()));
        return values;
    }

    private static List<String> fields(JsonNode errors) {
        List<String> fields = new ArrayList<>();
        errors.forEach(error -> fields.add(error.get("field").asString()));
        return fields;
    }
}
