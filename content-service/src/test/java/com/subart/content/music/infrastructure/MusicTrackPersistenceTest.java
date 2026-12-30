package com.subart.content.music.infrastructure;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.MusicTrackCommandService;
import com.subart.content.music.application.MusicTrackQueryService;
import com.subart.content.music.application.command.AddTrackPriceCommand;
import com.subart.content.music.application.command.CreateTrackCommand;
import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.application.command.UpdateTrackCommand;
import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.application.view.MusicTrackView;
import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.Money;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackCreditLine;
import com.subart.content.music.domain.MusicTrackDetails;
import com.subart.content.music.domain.MusicTrackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 트랙을 실제 DB에 저장하고 다시 읽는다. 같은 트랙을 두 요청이 겹쳐 바꾸는 경우도 본다.
// Docker가 떠 있어야 한다. 겹친 요청은 커밋해야 볼 수 있어서 되돌리지 않는다. 대신 테스트마다 새 트랙을 쓴다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MusicTrackPersistenceTest {

    // 목 데이터
    private static final Long CREATOR = 1L;
    private static final TrackCreditCommand COMPOSER = new TrackCreditCommand(MusicCreditRole.COMPOSER, "한새벽", null);
    private static final TrackCreditCommand VOCALIST = new TrackCreditCommand(MusicCreditRole.VOCALIST, "한새벽", null);
    private static final TrackCreditCommand ARRANGER = new TrackCreditCommand(MusicCreditRole.ARRANGER, "김정오", null);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private MusicTrackCommandService commandService;

    @Autowired
    private MusicTrackQueryService queryService;

    @Autowired
    private MusicTrackRepository tracks;

    @Autowired
    private MusicArtistRepository artists;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long artistId;
    private Long trackId;

    @BeforeEach
    void createTrack() {
        artistId = artists.save(MusicArtist.create(CREATOR, "새벽 라디오 " + UUID.randomUUID(), null, List.of())).getId();
        trackId = commandService.create(new CreateTrackCommand(CREATOR, artistId, "첫차", null, "ko", 3L, "새벽 네 시의 정류장",
            false, false, AiDisclosure.NOT_DECLARED, List.of(COMPOSER, VOCALIST))).id();
    }

    // ---- 저장하고 다시 읽기

    @Test
    @DisplayName("만든 트랙을 다시 읽으면 넣은 값이 그대로 나온다")
    void readsCreatedTrack() {
        MusicTrackView track = queryService.getTrack(trackId, CREATOR);

        assertEquals("첫차", track.title());
        assertEquals("ko", track.language());
        assertEquals(3L, track.genreId());
        assertEquals("새벽 네 시의 정류장", track.lyrics());
        assertFalse(track.inst());
        assertNull(track.price());
        assertEquals(2, track.credits().size());
        assertEquals(MusicCreditRole.COMPOSER, track.credits().get(0).role());
        assertEquals(MusicCreditRole.VOCALIST, track.credits().get(1).role());
    }

    @Test
    @DisplayName("가사와 언어를 지우면서 연주곡으로 바꿀 수 있다")
    void changesToInst() {
        commandService.update(new UpdateTrackCommand(trackId, CREATOR, null, null, "", null, "", true, null, null, null));

        MusicTrackView track = queryService.getTrack(trackId, CREATOR);
        assertTrue(track.inst());
        assertNull(track.lyrics());
        assertNull(track.language());
        assertEquals("첫차", track.title());
    }

    @Test
    @DisplayName("가사가 있는 트랙을 SQL로 직접 연주곡으로 바꾸면 DB가 거부한다")
    void databaseRejectsInstWithLyrics() {
        assertThrows(DataIntegrityViolationException.class, () ->
            jdbcTemplate.update("update music_track set is_inst = true where id = ?", trackId));
    }

    @Test
    @DisplayName("크레딧의 순서를 바꾸고 하나를 빼고 하나를 더하면 그대로 저장된다")
    void replacesCredits() {
        commandService.update(updateCredits(List.of(ARRANGER, COMPOSER)));

        MusicTrackView track = queryService.getTrack(trackId, CREATOR);
        assertEquals(2, track.credits().size());
        assertEquals(MusicCreditRole.ARRANGER, track.credits().get(0).role());
        assertEquals(MusicCreditRole.COMPOSER, track.credits().get(1).role());
    }

    @Test
    @DisplayName("가격을 두 번 정하면 버전이 둘이고, 현재 가격은 나중 것이다")
    void addsPrices() {
        commandService.addPrice(price("1000"));
        MusicTrackPriceInfo second = commandService.addPrice(price("1500"));

        MusicTrackView track = queryService.getTrack(trackId, CREATOR);
        assertNotNull(second.id());
        assertEquals(second.id(), track.price().id());
        assertEquals(new BigDecimal("1500.00"), track.price().amount());
        assertEquals(second.effectiveAt(), track.price().effectiveAt());
        assertEquals(2, countPrices());
    }

    @Test
    @DisplayName("한 번도 저장하지 않은 트랙에 가격을 정하고 저장하면 식별자가 모두 채워지고 그 가격이 현재 가격이다")
    void savesNewTrackWithPrice() {
        MusicTrack track = MusicTrack.create(CREATOR, artistId,
            new MusicTrackDetails("막차", null, null, 3L, null, false, false, AiDisclosure.NOT_DECLARED), List.of());
        track.addPrice(Money.trackPrice(new BigDecimal("1000")), 1L, Instant.parse("2026-12-29T03:00:00Z"));

        transaction.executeWithoutResult(status -> tracks.save(track));

        assertNotNull(track.getId());
        assertNotNull(track.getCurrentPriceVersionId());
        MusicTrackView saved = queryService.getTrack(track.getId(), CREATOR);
        assertEquals(track.getCurrentPriceVersionId(), saved.price().id());
        assertEquals(new BigDecimal("1000.00"), saved.price().amount());
    }

    @Test
    @DisplayName("같은 가격을 다시 보내면 버전이 늘지 않고 현재 버전을 돌려준다")
    void keepsSamePrice() {
        MusicTrackPriceInfo first = commandService.addPrice(price("1000"));
        MusicTrackPriceInfo again = commandService.addPrice(price("1000"));

        assertTrue(first.added());
        assertFalse(again.added());
        assertEquals(first.id(), again.id());
        assertEquals(1, countPrices());
    }

    // ---- 겹친 요청

    @Test
    @DisplayName("가격을 바꾸는 동안 다른 요청이 가격을 먼저 바꾸면 나중 요청은 거절되고 먼저 정한 가격이 남는다")
    void rejectsOverlappedPrice() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            MusicTrack track = tracks.findById(trackId).orElseThrow();
            inOtherRequest(() -> commandService.addPrice(price("3000")));
            commandService.addPrice(price("2000"));
        }));

        assertEquals(MusicErrorCode.TRACK_EDIT_CONFLICT, e.getErrorCode());
        assertEquals(new BigDecimal("3000.00"), queryService.getTrack(trackId, CREATOR).price().amount());
        assertEquals(1, countPrices());
    }

    @Test
    @DisplayName("두 요청이 같은 크레딧을 겹쳐 더하면 나중 요청은 500이 아니라 겹친 수정으로 거절된다")
    void rejectsOverlappedSameCredit() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            MusicTrack track = tracks.findById(trackId).orElseThrow();
            assertEquals(2, track.getCredits().size());
            inOtherRequest(() -> commandService.update(updateCredits(List.of(COMPOSER, VOCALIST, ARRANGER))));
            commandService.update(updateCredits(List.of(COMPOSER, VOCALIST, ARRANGER)));
        }));

        assertEquals(MusicErrorCode.TRACK_EDIT_CONFLICT, e.getErrorCode());
        assertEquals(3, queryService.getTrack(trackId, CREATOR).credits().size());
    }

    @Test
    @DisplayName("크레딧의 순서만 겹쳐 바꿔도 나중 요청은 거절된다")
    void rejectsOverlappedCreditOrder() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            MusicTrack track = tracks.findById(trackId).orElseThrow();
            assertEquals(2, track.getCredits().size());
            inOtherRequest(() -> commandService.update(updateCredits(List.of(VOCALIST, COMPOSER))));
            commandService.update(updateCredits(List.of(VOCALIST, COMPOSER)));
        }));

        assertEquals(MusicErrorCode.TRACK_EDIT_CONFLICT, e.getErrorCode());
    }

    @Test
    @DisplayName("ISRC를 확인한 뒤에 다른 트랙이 같은 ISRC를 먼저 저장하면 ISRC 중복으로 거절된다")
    void rejectsOverlappedIsrc() {
        BusinessException e = assertThrows(BusinessException.class, () -> transaction.executeWithoutResult(status -> {
            assertFalse(tracks.existsByIsrc(new Isrc("KRA402600077")));
            MusicTrack late = MusicTrack.create(CREATOR, artistId, new MusicTrackDetails("막차", new Isrc("KRA402600077"), null, 3L, null,
                false, false, AiDisclosure.NOT_DECLARED), List.of(new MusicTrackCreditLine(MusicCreditRole.COMPOSER, "한새벽", null)));
            inOtherRequest(() -> commandService.update(new UpdateTrackCommand(trackId, CREATOR, null, "KRA402600077", null, null, null, null, null, null, null)));
            tracks.save(late);
        }));

        assertEquals(MusicErrorCode.ISRC_DUPLICATED, e.getErrorCode());
    }

    // ---- 도우미

    // 다른 요청이 먼저 끝난 것처럼 만든다. 다른 스레드에서 돌려야 지금 트랜잭션과 따로 커밋된다.
    private static void inOtherRequest(Runnable request) {
        CompletableFuture.runAsync(request).join();
    }

    private UpdateTrackCommand updateCredits(List<TrackCreditCommand> credits) {
        return new UpdateTrackCommand(trackId, CREATOR, null, null, null, null, null, null, null, null, credits);
    }

    private AddTrackPriceCommand price(String amount) {
        return new AddTrackPriceCommand(trackId, CREATOR, new BigDecimal(amount));
    }

    private int countPrices() {
        return jdbcTemplate.queryForObject("select count(*) from music_track_price_version where track_id = ?", Integer.class, trackId);
    }
}
