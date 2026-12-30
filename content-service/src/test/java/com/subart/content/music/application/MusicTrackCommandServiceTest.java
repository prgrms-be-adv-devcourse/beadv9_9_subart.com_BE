package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.common.application.ContentErrorCode;
import com.subart.content.common.application.CreatorVerifier;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.command.AddTrackPriceCommand;
import com.subart.content.music.application.command.CreateTrackCommand;
import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.application.command.UpdateTrackCommand;
import com.subart.content.music.application.info.MusicTrackInfo;
import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicGenre;
import com.subart.content.music.domain.MusicGenreRepository;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackCreditLine;
import com.subart.content.music.domain.MusicTrackDetails;
import com.subart.content.music.domain.MusicTrackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// 트랙 등록, 수정, 가격 추가에서 서비스가 확인하는 것을 본다.
// 저장소와 포트를 목으로 바꾸고 목 데이터로 답하게 한다. DB와 Docker가 필요 없다.
@ExtendWith(MockitoExtension.class)
class MusicTrackCommandServiceTest {

    // 목 데이터
    private static final Long CREATOR = 1L;
    private static final Long OTHER_CREATOR = 2L;
    private static final UUID GUEST_ARTIST = UUID.fromString("0193e7d2-6d21-7b53-8e4f-7c201b9d5f32");
    private static final UUID POLICY = UUID.fromString("0193e7d2-7e32-7c64-9f50-8d312cae6043");
    private static final Long FOLK = 3L;                // 장르의 id
    private static final Long ROCK = 4L;
    private static final Long NOT_SELECTABLE = 99L;     // 없거나 꺼 둔 장르

    @Mock
    private MusicTrackRepository tracks;

    @Mock
    private MusicArtistRepository artists;

    @Mock
    private MusicGenreRepository genres;

    @Mock
    private CreatorVerifier creators;

    @Mock
    private PricePolicyProvider pricePolicies;

    private MusicTrackCommandService service;
    private MusicArtist artist;     // CREATOR의 아티스트
    private MusicTrack track;       // CREATOR의 트랙. 제목 "첫차", ISRC KRA402600001, 언어 ko, 장르 FOLK, 가사와 크레딧이 있다

    @BeforeEach
    void setUp() {
        service = new MusicTrackCommandService(tracks, artists, genres, creators, pricePolicies);
        artist = MusicArtist.create(CREATOR, "새벽 라디오", null, List.of());
        track = MusicTrack.create(CREATOR, artist.getId(),
            new MusicTrackDetails("첫차", new Isrc("KRA402600001"), "ko", FOLK, "새벽 네 시의 정류장",
                false, false, AiDisclosure.NOT_DECLARED),
            List.of(new MusicTrackCreditLine(MusicCreditRole.COMPOSER, "한새벽", null)));
    }

    // ---- 등록

    @Test
    @DisplayName("등록: 창작자가 아니면 거절한다")
    void createRejectsNonCreator() {
        given(creators.isCreator(CREATOR)).willReturn(false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(newTrack(null, FOLK, List.of())));

        assertEquals(ContentErrorCode.CREATOR_REQUIRED, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 대표 아티스트가 없으면 거절한다")
    void createRejectsUnknownArtist() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(newTrack(null, FOLK, List.of())));

        assertEquals(MusicErrorCode.ARTIST_NOT_FOUND, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 대표 아티스트가 남의 것이면 거절한다")
    void createRejectsArtistOfOtherCreator() {
        MusicArtist others = MusicArtist.create(OTHER_CREATOR, "한낮 라디오", null, List.of());
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(others.getId())).willReturn(Optional.of(others));

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(new CreateTrackCommand(CREATOR, others.getId(),
            "막차", null, null, FOLK, null, false, false, AiDisclosure.NOT_DECLARED, List.of())));

        assertEquals(MusicErrorCode.ARTIST_NOT_OWNED, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 다른 트랙이 쓰는 ISRC면 거절한다. 하이픈이 있어도 같은 것으로 본다")
    void createRejectsDuplicatedIsrc() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.of(artist));
        given(tracks.existsByIsrc(new Isrc("KRA402600002"))).willReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(newTrack("KR-A40-26-00002", FOLK, List.of())));

        assertEquals(MusicErrorCode.ISRC_DUPLICATED, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 고를 수 없는 장르면 거절한다")
    void createRejectsUnselectableGenre() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.of(artist));
        given(genres.findActiveByIds(List.of(NOT_SELECTABLE))).willReturn(List.of());

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(newTrack(null, NOT_SELECTABLE, List.of())));

        assertEquals(MusicErrorCode.GENRE_NOT_SELECTABLE, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 크레딧이 가리키는 아티스트가 없으면 거절한다")
    void createRejectsUnknownCreditArtist() {
        MusicGenre folk = mock(MusicGenre.class);
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.of(artist));
        given(genres.findActiveByIds(List.of(FOLK))).willReturn(List.of(folk));
        given(artists.existAll(Set.of(GUEST_ARTIST))).willReturn(false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.create(newTrack(null, FOLK,
            List.of(new TrackCreditCommand(MusicCreditRole.FEATURED_ARTIST, "손님", GUEST_ARTIST)))));

        assertEquals(MusicErrorCode.TRACK_CREDIT_ARTIST_NOT_FOUND, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("등록: 요청한 창작자의 트랙으로 저장하고 결과를 돌려준다")
    void createSavesTrack() {
        MusicGenre rock = mock(MusicGenre.class);
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.of(artist));
        given(genres.findActiveByIds(List.of(ROCK))).willReturn(List.of(rock));
        given(artists.existAll(Set.of(GUEST_ARTIST))).willReturn(true);

        MusicTrackInfo info = service.create(newTrack("KRA402600002", ROCK,
            List.of(new TrackCreditCommand(MusicCreditRole.FEATURED_ARTIST, "손님", GUEST_ARTIST))));

        verify(tracks).save(any());
        assertEquals(CREATOR, info.ownerCreatorId());
        assertEquals(artist.getId(), info.primaryArtistId());
        assertEquals("막차", info.title());
        assertEquals("KRA402600002", info.isrc());
        assertEquals(ROCK, info.genreId());
        assertEquals(GUEST_ARTIST, info.credits().get(0).artistId());
        assertNull(info.currentPriceVersionId());
    }

    @Test
    @DisplayName("등록: 연주곡의 가사와 언어를 빈 문자열로 보내면 없는 것으로 본다")
    void createInstWithEmptyLyrics() {
        MusicGenre folk = mock(MusicGenre.class);
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.findById(artist.getId())).willReturn(Optional.of(artist));
        given(genres.findActiveByIds(List.of(FOLK))).willReturn(List.of(folk));

        MusicTrackInfo info = service.create(new CreateTrackCommand(CREATOR, artist.getId(),
            "새벽 산책", "", "", FOLK, "", true, false, AiDisclosure.NOT_DECLARED, List.of()));

        assertTrue(info.inst());
        assertFalse(info.explicit());
        assertNull(info.isrc());
        assertNull(info.language());
        assertEquals(FOLK, info.genreId());
        assertNull(info.lyrics());
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 없는 트랙이면 거절한다")
    void updateRejectsUnknownTrack() {
        given(tracks.findById(track.getId())).willReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> service.update(updateTitle(CREATOR, "막차")));

        assertEquals(MusicErrorCode.TRACK_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("수정: 남의 트랙이면 거절하고 바꾸지 않는다")
    void updateRejectsOtherCreator() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        BusinessException e = assertThrows(BusinessException.class, () -> service.update(updateTitle(OTHER_CREATOR, "막차")));

        assertEquals(MusicErrorCode.TRACK_NOT_OWNED, e.getErrorCode());
        assertEquals("첫차", track.getTitle());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("수정: 제목만 보내면 나머지는 그대로다")
    void updateKeepsWhatIsNotSent() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        MusicTrackInfo info = service.update(updateTitle(CREATOR, "막차"));

        verify(tracks).save(track);
        assertEquals("막차", info.title());
        assertEquals("KRA402600001", info.isrc());
        assertEquals("ko", info.language());
        assertEquals(FOLK, info.genreId());
        assertEquals("새벽 네 시의 정류장", info.lyrics());
        assertEquals(1, info.credits().size());
    }

    @Test
    @DisplayName("수정: ISRC, 언어, 가사는 빈 문자열을 보내면 지워지고, 보내지 않은 제목과 장르는 그대로다")
    void updateClearsWithEmptyString() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        MusicTrackInfo info = service.update(new UpdateTrackCommand(track.getId(), CREATOR, null, "", "", null, "", null, null, null, null));

        assertEquals("첫차", info.title());
        assertNull(info.isrc());
        assertNull(info.language());
        assertEquals(FOLK, info.genreId());
        assertNull(info.lyrics());
    }

    @Test
    @DisplayName("수정: 가사가 있는 트랙을 연주곡으로만 바꾸면 거절한다")
    void updateRejectsInstWithLyrics() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        BusinessException e = assertThrows(BusinessException.class, () -> service.update(
            new UpdateTrackCommand(track.getId(), CREATOR, null, null, null, null, null, true, null, null, null)));

        assertEquals(MusicErrorCode.TRACK_INST_LYRICS_NOT_ALLOWED, e.getErrorCode());
        assertFalse(track.isInst());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("수정: 지금 쓰는 ISRC와 장르를 그대로 다시 보내면 겹치거나 꺼진 것으로 보지 않는다")
    void updateAcceptsCurrentIsrcAndGenre() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        MusicTrackInfo info = service.update(
            new UpdateTrackCommand(track.getId(), CREATOR, null, "KRA402600001", null, FOLK, null, null, null, null, null));

        assertEquals("KRA402600001", info.isrc());
        assertEquals(FOLK, info.genreId());
    }

    @Test
    @DisplayName("수정: 빈 크레딧 목록을 보내면 모두 지운다")
    void updateRemovesCredits() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        MusicTrackInfo info = service.update(new UpdateTrackCommand(track.getId(), CREATOR, null, null, null, null, null, null, null, null, List.of()));

        assertEquals(0, info.credits().size());
    }

    // ---- 가격

    @Test
    @DisplayName("가격: 남의 트랙이면 거절하고 가격을 더하지 않는다")
    void addPriceRejectsOtherCreator() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        BusinessException e = assertThrows(BusinessException.class, () -> service.addPrice(
            new AddTrackPriceCommand(track.getId(), OTHER_CREATOR, new BigDecimal("1000"))));

        assertEquals(MusicErrorCode.TRACK_NOT_OWNED, e.getErrorCode());
        assertTrue(track.currentPrice().isEmpty());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("가격: 규칙에 어긋난 금액이면 거절한다")
    void addPriceRejectsInvalidAmount() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));

        BusinessException e = assertThrows(BusinessException.class, () -> service.addPrice(
            new AddTrackPriceCommand(track.getId(), CREATOR, new BigDecimal("100.5"))));

        assertEquals(MusicErrorCode.TRACK_PRICE_INVALID, e.getErrorCode());
        verify(tracks, never()).save(any());
    }

    @Test
    @DisplayName("가격: 새 가격이면 지금의 정책 버전과 함께 더하고 added가 true다")
    void addPriceAddsVersion() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));
        given(pricePolicies.currentVersionId()).willReturn(POLICY);

        MusicTrackPriceInfo info = service.addPrice(new AddTrackPriceCommand(track.getId(), CREATOR, new BigDecimal("1000")));

        verify(tracks).save(track);
        assertTrue(info.added());
        assertEquals(new BigDecimal("1000.00"), info.amount());
        assertEquals(POLICY, info.policyVersionId());
        assertEquals(track.getCurrentPriceVersionId(), info.id());
    }

    @Test
    @DisplayName("가격: 지금과 같은 금액이면 현재 버전을 돌려주고 added가 false다")
    void addPriceKeepsSameAmount() {
        given(tracks.findById(track.getId())).willReturn(Optional.of(track));
        given(pricePolicies.currentVersionId()).willReturn(POLICY);
        MusicTrackPriceInfo first = service.addPrice(new AddTrackPriceCommand(track.getId(), CREATOR, new BigDecimal("1000")));

        MusicTrackPriceInfo again = service.addPrice(new AddTrackPriceCommand(track.getId(), CREATOR, new BigDecimal("1000")));

        assertFalse(again.added());
        assertEquals(first.id(), again.id());
        assertEquals(1, track.getPriceVersions().size());
    }

    // ---- 도우미

    private CreateTrackCommand newTrack(String isrc, Long genreId, List<TrackCreditCommand> credits) {
        return new CreateTrackCommand(CREATOR, artist.getId(), "막차", isrc, null, genreId, null, false, false, AiDisclosure.NOT_DECLARED, credits);
    }

    private UpdateTrackCommand updateTitle(Long requester, String title) {
        return new UpdateTrackCommand(track.getId(), requester, title, null, null, null, null, null, null, null, null);
    }
}
