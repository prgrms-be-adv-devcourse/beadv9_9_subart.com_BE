package com.subart.content.music.presentation;

import com.subart.content.common.application.CreatorVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// 트랙 등록, 수정, 조회와 가격 추가를 컨트롤러에서 DB까지 이어서 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 실제처럼 요청마다 따로 커밋된다. 되돌리지 않는 대신 테스트마다 새 아티스트와 새 트랙을 쓴다.
// - 창작자는 목 데이터다. user-service가 없으므로 창작자 확인 포트를 목으로 바꾼다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicTrackApiTest {

    // 목 데이터
    private static final UUID CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final UUID OTHER_CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e88");
    private static final UUID NOT_A_CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e99");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private CreatorVerifier creatorVerifier;

    private MockMvc mockMvc;
    private String artistId;    // CREATOR의 아티스트
    private String trackId;     // CREATOR의 트랙. 제목 "첫차", 언어 ko, 장르 folk, 가사와 작곡 크레딧이 있다

    @BeforeEach
    void createTrack() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        given(creatorVerifier.isCreator(any())).willReturn(true);
        given(creatorVerifier.isCreator(NOT_A_CREATOR)).willReturn(false);

        artistId = json(send(post("/music/artists"), CREATOR, """
            {"name": "새벽 라디오 %s"}""".formatted(UUID.randomUUID()))).get("id").asString();
        trackId = json(send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "첫차", "language": "ko", "genreCode": "folk", "lyrics": "새벽 네 시의 정류장",
             "inst": false, "explicit": false, "aiDisclosure": "NOT_DECLARED",
             "credits": [{"role": "COMPOSER", "displayName": "한새벽"}]}""".formatted(artistId))).get("id").asString();
    }

    // ---- 등록

    @Test
    @DisplayName("등록: 201과 Location을 돌려주고, 트랙은 DRAFT이며 가격은 아직 없다")
    void createReturnsTrack() throws Exception {
        MockHttpServletResponse response = send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "막차", "isrc": "KR-A40-26-00011", "inst": false, "explicit": true, "aiDisclosure": "DECLARED_AI",
             "credits": [{"role": "VOCALIST", "displayName": "한새벽", "artistId": "%s"}]}""".formatted(artistId, artistId));
        JsonNode track = json(response);

        assertEquals(201, response.getStatus());
        assertEquals("/music/tracks/" + track.get("id").asString(), response.getHeader("Location"));
        assertEquals("막차", track.get("title").asString());
        assertEquals("KRA402600011", track.get("isrc").asString());
        assertFalse(track.get("inst").asBoolean());
        assertTrue(track.get("explicit").asBoolean());
        assertEquals("DECLARED_AI", track.get("aiDisclosure").asString());
        assertEquals("DRAFT", track.get("status").asString());
        assertTrue(track.get("lyrics").isNull());
        assertTrue(track.get("price").isNull());
        assertEquals("VOCALIST", track.get("credits").get(0).get("role").asString());
        assertEquals(artistId, track.get("credits").get(0).get("artistId").asString());
    }

    @Test
    @DisplayName("등록: creatorId 헤더가 없으면 401 LOGIN_REQUIRED")
    void createRejectsMissingHeader() throws Exception {
        assertProblem(401, "LOGIN_REQUIRED", send(post("/music/tracks"), null, song("막차")));
    }

    @Test
    @DisplayName("등록: 창작자가 아니면 403 CREATOR_REQUIRED")
    void createRejectsNonCreator() throws Exception {
        assertProblem(403, "CREATOR_REQUIRED", send(post("/music/tracks"), NOT_A_CREATOR, song("막차")));
    }

    @Test
    @DisplayName("등록: 대표 아티스트가 남의 것이면 403 ARTIST_NOT_OWNED")
    void createRejectsArtistOfOtherCreator() throws Exception {
        assertProblem(403, "ARTIST_NOT_OWNED", send(post("/music/tracks"), OTHER_CREATOR, song("막차")));
    }

    @Test
    @DisplayName("등록: 제목이 비어 있으면 400 VALIDATION_FAILED이고 어느 항목인지 알려 준다")
    void createRejectsEmptyTitle() throws Exception {
        MockHttpServletResponse response = send(post("/music/tracks"), CREATOR, song(""));

        assertProblem(400, "VALIDATION_FAILED", response);
        assertEquals("title", json(response).get("errors").get(0).get("field").asString());
    }

    @Test
    @DisplayName("등록: 크레딧의 이름이 비어 있으면 400 VALIDATION_FAILED이고 몇 번째 크레딧인지 알려 준다")
    void createRejectsEmptyCreditName() throws Exception {
        MockHttpServletResponse response = send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "막차", "inst": false, "explicit": false, "aiDisclosure": "NOT_DECLARED",
             "credits": [{"role": "COMPOSER", "displayName": "한새벽"}, {"role": "VOCALIST", "displayName": ""}]}""".formatted(artistId));

        assertProblem(400, "VALIDATION_FAILED", response);
        assertEquals("credits[1].displayName", json(response).get("errors").get(0).get("field").asString());
    }

    @Test
    @DisplayName("등록: 연주곡에 가사가 있으면 400 TRACK_INST_LYRICS_NOT_ALLOWED")
    void createRejectsInstWithLyrics() throws Exception {
        assertProblem(400, "TRACK_INST_LYRICS_NOT_ALLOWED", send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "새벽 산책", "lyrics": "라라라", "inst": true, "explicit": false,
             "aiDisclosure": "NOT_DECLARED"}""".formatted(artistId)));
    }

    @Test
    @DisplayName("등록: 같은 역할에 같은 이름이 두 번 있으면 400 TRACK_CREDIT_INVALID")
    void createRejectsDuplicatedCredit() throws Exception {
        assertProblem(400, "TRACK_CREDIT_INVALID", send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "막차", "inst": false, "explicit": false, "aiDisclosure": "NOT_DECLARED",
             "credits": [{"role": "COMPOSER", "displayName": "한새벽"}, {"role": "COMPOSER", "displayName": "한새벽"}]}""".formatted(artistId)));
    }

    @Test
    @DisplayName("등록: 크레딧이 가리키는 아티스트가 없으면 400 TRACK_CREDIT_ARTIST_NOT_FOUND")
    void createRejectsUnknownCreditArtist() throws Exception {
        assertProblem(400, "TRACK_CREDIT_ARTIST_NOT_FOUND", send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "막차", "inst": false, "explicit": false, "aiDisclosure": "NOT_DECLARED",
             "credits": [{"role": "FEATURED_ARTIST", "displayName": "손님", "artistId": "%s"}]}""".formatted(artistId, UUID.randomUUID())));
    }

    @Test
    @DisplayName("등록: 다른 트랙이 쓰는 ISRC면 409 ISRC_DUPLICATED")
    void createRejectsDuplicatedIsrc() throws Exception {
        send(patch("/music/tracks/" + trackId), CREATOR, """
            {"isrc": "KRA402600012"}""");

        assertProblem(409, "ISRC_DUPLICATED", send(post("/music/tracks"), CREATOR, """
            {"primaryArtistId": "%s", "title": "막차", "isrc": "KR-A40-26-00012", "inst": false, "explicit": false,
             "aiDisclosure": "NOT_DECLARED"}""".formatted(artistId)));
    }

    // ---- 조회

    @Test
    @DisplayName("조회: 소유자는 DRAFT 트랙을 본다")
    void ownerReadsDraft() throws Exception {
        MockHttpServletResponse response = send(get("/music/tracks/" + trackId), CREATOR, null);
        JsonNode track = json(response);

        assertEquals(200, response.getStatus());
        assertEquals("첫차", track.get("title").asString());
        assertEquals("새벽 네 시의 정류장", track.get("lyrics").asString());
        assertEquals("한새벽", track.get("credits").get(0).get("displayName").asString());
    }

    @Test
    @DisplayName("조회: 다른 창작자에게 DRAFT 트랙은 404다")
    void hidesDraftFromOtherCreator() throws Exception {
        assertProblem(404, "TRACK_NOT_FOUND", send(get("/music/tracks/" + trackId), OTHER_CREATOR, null));
    }

    @Test
    @DisplayName("조회: 헤더가 없어도 부를 수 있고, DRAFT 트랙은 404다")
    void hidesDraftFromGuest() throws Exception {
        assertProblem(404, "TRACK_NOT_FOUND", send(get("/music/tracks/" + trackId), null, null));
    }

    @Test
    @DisplayName("조회: 식별자가 UUID가 아니면 400 BAD_REQUEST")
    void getRejectsMalformedId() throws Exception {
        assertProblem(400, "BAD_REQUEST", send(get("/music/tracks/abc"), CREATOR, null));
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 보낸 항목만 바뀌고 나머지와 가격은 그대로다")
    void updateChangesOnlySentFields() throws Exception {
        send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 1000}""");

        MockHttpServletResponse response = send(patch("/music/tracks/" + trackId), CREATOR, """
            {"title": "첫차 (Remastered)"}""");
        JsonNode track = json(response);

        assertEquals(200, response.getStatus());
        assertEquals("첫차 (Remastered)", track.get("title").asString());
        assertEquals("ko", track.get("language").asString());
        assertEquals("folk", track.get("genreCode").asString());
        assertEquals(1000, track.get("price").get("amount").asInt());
        assertEquals(1, track.get("credits").size());
    }

    @Test
    @DisplayName("수정: 가사와 언어를 빈 문자열로 보내면서 연주곡으로 바꿀 수 있다")
    void updateChangesToInst() throws Exception {
        send(patch("/music/tracks/" + trackId), CREATOR, """
            {"inst": true, "lyrics": "", "language": ""}""");

        JsonNode track = json(send(get("/music/tracks/" + trackId), CREATOR, null));
        assertTrue(track.get("inst").asBoolean());
        assertTrue(track.get("lyrics").isNull());
        assertTrue(track.get("language").isNull());
    }

    @Test
    @DisplayName("수정: 가사가 있는 트랙에 연주곡 표시만 보내면 400이고 바뀌지 않는다")
    void updateRejectsInstWithLyrics() throws Exception {
        assertProblem(400, "TRACK_INST_LYRICS_NOT_ALLOWED", send(patch("/music/tracks/" + trackId), CREATOR, """
            {"title": "바뀐 제목", "inst": true}"""));

        JsonNode track = json(send(get("/music/tracks/" + trackId), CREATOR, null));
        assertEquals("첫차", track.get("title").asString());
        assertFalse(track.get("inst").asBoolean());
    }

    @Test
    @DisplayName("수정: 소유자가 아니면 403 TRACK_NOT_OWNED")
    void updateRejectsOtherCreator() throws Exception {
        assertProblem(403, "TRACK_NOT_OWNED", send(patch("/music/tracks/" + trackId), OTHER_CREATOR, """
            {"title": "바뀐 제목"}"""));
    }

    @Test
    @DisplayName("수정: 없는 트랙이면 404 TRACK_NOT_FOUND")
    void updateRejectsUnknownTrack() throws Exception {
        assertProblem(404, "TRACK_NOT_FOUND", send(patch("/music/tracks/" + UUID.randomUUID()), CREATOR, """
            {"title": "바뀐 제목"}"""));
    }

    @Test
    @DisplayName("수정: 제목에 NUL 문자가 있으면 500이 아니라 400 VALIDATION_FAILED")
    void updateRejectsNul() throws Exception {
        assertProblem(400, "VALIDATION_FAILED", send(patch("/music/tracks/" + trackId), CREATOR, """
            {"title": "첫\\u0000차"}"""));
    }

    @Test
    @DisplayName("수정: 가사에 백스페이스 문자가 있으면 400 VALIDATION_FAILED이고 가사는 그대로다")
    void updateRejectsControlCharacter() throws Exception {
        assertProblem(400, "VALIDATION_FAILED", send(patch("/music/tracks/" + trackId), CREATOR, """
            {"lyrics": "새벽\\b"}"""));

        JsonNode track = json(send(get("/music/tracks/" + trackId), CREATOR, null));
        assertEquals("새벽 네 시의 정류장", track.get("lyrics").asString());
    }

    @Test
    @DisplayName("수정: 가사의 줄바꿈과 탭은 보낸 그대로 저장한다")
    void updateKeepsLineBreaks() throws Exception {
        send(patch("/music/tracks/" + trackId), CREATOR, """
            {"lyrics": "새벽\\r\\n\\t정류장"}""");

        JsonNode track = json(send(get("/music/tracks/" + trackId), CREATOR, null));
        assertEquals("새벽\r\n\t정류장", track.get("lyrics").asString());
    }

    // ---- 가격

    @Test
    @DisplayName("가격: 새 가격은 201이고, 조회하면 그 버전과 금액이 현재 가격이다")
    void addPriceBecomesCurrent() throws Exception {
        MockHttpServletResponse response = send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 1000}""");
        JsonNode price = json(response);

        assertEquals(201, response.getStatus());
        assertEquals(trackId, price.get("trackId").asString());
        assertEquals(1000, price.get("amount").asInt());
        assertEquals("KRW", price.get("currency").asString());

        JsonNode current = json(send(get("/music/tracks/" + trackId), CREATOR, null)).get("price");
        assertEquals(price.get("id").asString(), current.get("id").asString());
        assertEquals(1000, current.get("amount").asInt());
        assertEquals(price.get("effectiveAt").asString(), current.get("effectiveAt").asString());
    }

    @Test
    @DisplayName("가격: 같은 금액을 다시 보내면 200이고 같은 버전을 돌려준다")
    void addSamePriceReturnsCurrent() throws Exception {
        MockHttpServletResponse first = send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 1000}""");
        MockHttpServletResponse again = send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 1000}""");

        assertEquals(201, first.getStatus());
        assertEquals(200, again.getStatus());
        assertEquals(json(first).get("id").asString(), json(again).get("id").asString());
    }

    @Test
    @DisplayName("가격: 99원은 400 VALIDATION_FAILED")
    void addPriceRejectsTooLow() throws Exception {
        assertProblem(400, "VALIDATION_FAILED", send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 99}"""));
    }

    @Test
    @DisplayName("가격: 100.5원은 400 TRACK_PRICE_INVALID")
    void addPriceRejectsFraction() throws Exception {
        assertProblem(400, "TRACK_PRICE_INVALID", send(post("/music/tracks/" + trackId + "/prices"), CREATOR, """
            {"amount": 100.5}"""));
    }

    @Test
    @DisplayName("가격: 소유자가 아니면 403 TRACK_NOT_OWNED")
    void addPriceRejectsOtherCreator() throws Exception {
        assertProblem(403, "TRACK_NOT_OWNED", send(post("/music/tracks/" + trackId + "/prices"), OTHER_CREATOR, """
            {"amount": 1000}"""));
    }

    // ---- 도우미

    // 요청을 보낸다. creatorId가 null이면 헤더를, json이 null이면 본문을 넣지 않는다.
    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, UUID creatorId, String json) throws Exception {
        if (creatorId != null) {
            request.header("creatorId", creatorId.toString());
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request).andReturn().getResponse();
    }

    private JsonNode json(MockHttpServletResponse response) throws Exception {
        return jsonMapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
    }

    private void assertProblem(int status, String code, MockHttpServletResponse response) throws Exception {
        assertEquals(status, response.getStatus());
        assertEquals(code, json(response).get("code").asString());
    }

    // 필수 항목만 있는 노래의 등록 요청
    private String song(String title) {
        return """
            {"primaryArtistId": "%s", "title": "%s", "inst": false, "explicit": false, "aiDisclosure": "NOT_DECLARED"}""".formatted(artistId, title);
    }
}
