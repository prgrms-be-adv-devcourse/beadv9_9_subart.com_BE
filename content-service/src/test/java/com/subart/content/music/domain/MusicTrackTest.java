package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 트랙의 불변식. 값을 직접 넣어 만들고 결과를 본다.
class MusicTrackTest {

    // 목 데이터
    private static final Long OWNER = 1L;
    private static final UUID ARTIST = UUID.fromString("0193e7d2-5c10-7a42-9d3e-6b1f0a8c4e21");
    private static final UUID GUEST_ARTIST = UUID.fromString("0193e7d2-6d21-7b53-8e4f-7c201b9d5f32");
    private static final UUID POLICY = UUID.fromString("0193e7d2-7e32-7c64-9f50-8d312cae6043");
    private static final UUID OTHER_POLICY = UUID.fromString("0193e7d2-8f43-7d75-a061-9e423dbf7154");
    private static final Instant NOON = Instant.parse("2026-12-28T03:00:00Z");

    private static final Long GENRE = 3L;
    private static final Long OTHER_GENRE = 4L;
    private static final MusicTrackDetails DETAILS = new MusicTrackDetails(
        "첫차", new Isrc("KRA402600001"), "ko", GENRE, "새벽 네 시의 정류장", false, false, AiDisclosure.NOT_DECLARED);
    private static final MusicTrackCreditLine COMPOSER = new MusicTrackCreditLine(MusicCreditRole.COMPOSER, "한새벽", null);
    private static final MusicTrackCreditLine VOCALIST = new MusicTrackCreditLine(MusicCreditRole.VOCALIST, "한새벽", null);

    // ---- 만들기

    @Test
    @DisplayName("만들면 식별자가 채워지고 DRAFT이며 가격은 아직 없다")
    void createsDraft() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(COMPOSER));

        assertNotNull(track.getId());
        assertEquals(OWNER, track.getOwnerCreatorId());
        assertEquals(ARTIST, track.getPrimaryArtistId());
        assertEquals("첫차", track.getTitle());
        assertEquals(MusicPublicationStatus.DRAFT, track.getStatus());
        assertEquals(1, track.getCredits().size());
        assertTrue(track.currentPrice().isEmpty());
    }

    @Test
    @DisplayName("소유 창작자가 없으면 만들 수 없다")
    void rejectsMissingOwner() {
        assertThrows(IllegalArgumentException.class, () -> MusicTrack.create(null, ARTIST, DETAILS, List.of()));
    }

    @Test
    @DisplayName("대표 아티스트가 없으면 만들 수 없다")
    void rejectsMissingArtist() {
        assertThrows(IllegalArgumentException.class, () -> MusicTrack.create(OWNER, null, DETAILS, List.of()));
    }

    // ---- 트랙 정보

    @Test
    @DisplayName("트랙 정보를 바꾸면 모든 항목이 바뀌고, null을 넣은 선택 항목은 지워진다")
    void updatesInfo() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());

        track.updateInfo(new MusicTrackDetails("막차", null, null, OTHER_GENRE, null, false, true, AiDisclosure.DECLARED_AI));

        assertEquals("막차", track.getTitle());
        assertNull(track.getIsrc());
        assertNull(track.getLanguage());
        assertEquals(OTHER_GENRE, track.getGenreId());
        assertNull(track.getLyrics());
        assertTrue(track.isExplicit());
        assertEquals(AiDisclosure.DECLARED_AI, track.getAiDisclosure());
    }

    @Test
    @DisplayName("제목에 보이는 글자가 없으면 거절한다")
    void rejectsInvisibleTitle() {
        MusicTrackDetails details = new MusicTrackDetails("\u200B", null, null, GENRE, null, false, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_TITLE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("제목이 201자면 거절한다")
    void rejectsTooLongTitle() {
        MusicTrackDetails details = new MusicTrackDetails("가".repeat(201), null, null, GENRE, null, false, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_TITLE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("제목에 NUL 문자가 있으면 거절한다")
    void rejectsNulInTitle() {
        MusicTrackDetails details = new MusicTrackDetails("첫\0차", null, null, GENRE, null, false, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_TITLE_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("언어 태그의 형식이 아니면 거절한다")
    void rejectsMalformedLanguage() {
        MusicTrackDetails details = new MusicTrackDetails("첫차", null, "한국어", GENRE, null, false, false, AiDisclosure.NOT_DECLARED);

        assertThrows(IllegalArgumentException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
    }

    @Test
    @DisplayName("가사에 백스페이스 문자가 있으면 거절한다")
    void rejectsControlCharacterInLyrics() {
        MusicTrackDetails details = new MusicTrackDetails("첫차", null, null, GENRE, "새벽\b", false, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_LYRICS_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("가사가 20,001자면 거절하고, 함께 보낸 제목도 바꾸지 않는다")
    void rejectsTooLongLyrics() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        MusicTrackDetails details = new MusicTrackDetails("막차", null, null, GENRE, "가".repeat(20_001), false, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> track.updateInfo(details));
        assertEquals(MusicErrorCode.TRACK_LYRICS_INVALID, e.getErrorCode());
        assertEquals("첫차", track.getTitle());
    }

    @Test
    @DisplayName("장르가 없으면 거절한다")
    void rejectsMissingGenre() {
        MusicTrackDetails details = new MusicTrackDetails("첫차", null, null, null, null, false, false, AiDisclosure.NOT_DECLARED);

        assertThrows(IllegalArgumentException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
    }

    @Test
    @DisplayName("AI 창작물 표시가 없으면 거절한다")
    void rejectsMissingAiDisclosure() {
        MusicTrackDetails details = new MusicTrackDetails("첫차", null, null, GENRE, null, false, false, null);

        assertThrows(IllegalArgumentException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
    }

    // ---- 연주곡

    @Test
    @DisplayName("가사와 가사 언어가 없는 연주곡을 만들 수 있다")
    void createsInst() {
        MusicTrackDetails details = new MusicTrackDetails("새벽 산책", null, null, GENRE, null, true, false, AiDisclosure.NOT_DECLARED);

        MusicTrack track = MusicTrack.create(OWNER, ARTIST, details, List.of());

        assertTrue(track.isInst());
        assertFalse(track.isExplicit());
    }

    @Test
    @DisplayName("연주곡에 가사가 있으면 거절한다")
    void rejectsInstWithLyrics() {
        MusicTrackDetails details = new MusicTrackDetails("새벽 산책", null, null, GENRE, "새벽 네 시의 정류장", true, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_INST_LYRICS_NOT_ALLOWED, e.getErrorCode());
    }

    @Test
    @DisplayName("연주곡에 가사 언어가 있으면 거절한다")
    void rejectsInstWithLanguage() {
        MusicTrackDetails details = new MusicTrackDetails("새벽 산책", null, "ko", GENRE, null, true, false, AiDisclosure.NOT_DECLARED);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, details, List.of()));
        assertEquals(MusicErrorCode.TRACK_INST_LYRICS_NOT_ALLOWED, e.getErrorCode());
    }

    @Test
    @DisplayName("연주곡이 아니어도 가사를 비워 둘 수 있다")
    void acceptsSongWithoutLyrics() {
        MusicTrackDetails details = new MusicTrackDetails("첫차", null, null, GENRE, null, false, false, AiDisclosure.NOT_DECLARED);

        MusicTrack track = MusicTrack.create(OWNER, ARTIST, details, List.of());

        assertFalse(track.isInst());
        assertNull(track.getLyrics());
    }

    // ---- 크레딧

    @Test
    @DisplayName("크레딧은 넣은 순서가 표기 순서가 된다")
    void keepsCreditOrder() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(VOCALIST, COMPOSER));

        assertEquals(MusicCreditRole.VOCALIST, track.getCredits().get(0).getRole());
        assertEquals(0, track.getCredits().get(0).getSortOrder());
        assertEquals(MusicCreditRole.COMPOSER, track.getCredits().get(1).getRole());
        assertEquals(1, track.getCredits().get(1).getSortOrder());
    }

    @Test
    @DisplayName("크레딧을 바꿀 때 역할과 이름이 같은 것은 지우지 않고 남겨서 고친다")
    void keepsSameCredit() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(COMPOSER, VOCALIST));
        UUID vocalistId = track.getCredits().get(1).getId();

        track.replaceCredits(List.of(new MusicTrackCreditLine(MusicCreditRole.VOCALIST, "한새벽", GUEST_ARTIST)));

        assertEquals(1, track.getCredits().size());
        assertEquals(vocalistId, track.getCredits().get(0).getId());
        assertEquals(GUEST_ARTIST, track.getCredits().get(0).getArtistId());
        assertEquals(0, track.getCredits().get(0).getSortOrder());
    }

    @Test
    @DisplayName("빈 목록을 넣으면 크레딧을 모두 지운다")
    void clearsCredits() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(COMPOSER));

        track.replaceCredits(List.of());

        assertTrue(track.getCredits().isEmpty());
    }

    @Test
    @DisplayName("같은 역할과 이름이 두 번 있으면 거절하고, 있던 크레딧은 그대로다")
    void rejectsDuplicatedCredit() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(COMPOSER));

        BusinessException e = assertThrows(BusinessException.class, () -> track.replaceCredits(List.of(VOCALIST, VOCALIST)));
        assertEquals(MusicErrorCode.TRACK_CREDIT_INVALID, e.getErrorCode());
        assertEquals(1, track.getCredits().size());
        assertEquals(MusicCreditRole.COMPOSER, track.getCredits().get(0).getRole());
    }

    @Test
    @DisplayName("크레딧이 51개면 거절한다")
    void rejectsTooManyCredits() {
        List<MusicTrackCreditLine> lines = new ArrayList<>();
        for (int i = 1; i <= 51; i++) {
            lines.add(new MusicTrackCreditLine(MusicCreditRole.PERFORMER, "연주자 " + i, null));
        }

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, DETAILS, lines));
        assertEquals(MusicErrorCode.TRACK_CREDIT_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("표기 이름에 보이는 글자가 없으면 거절한다")
    void rejectsInvisibleCreditName() {
        MusicTrackCreditLine line = new MusicTrackCreditLine(MusicCreditRole.COMPOSER, " ", null);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(line)));
        assertEquals(MusicErrorCode.TRACK_CREDIT_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("표기 이름이 101자면 거절한다")
    void rejectsTooLongCreditName() {
        MusicTrackCreditLine line = new MusicTrackCreditLine(MusicCreditRole.COMPOSER, "가".repeat(101), null);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(line)));
        assertEquals(MusicErrorCode.TRACK_CREDIT_INVALID, e.getErrorCode());
    }

    @Test
    @DisplayName("표기 이름에 NUL 문자가 있으면 거절한다")
    void rejectsNulInCreditName() {
        MusicTrackCreditLine line = new MusicTrackCreditLine(MusicCreditRole.COMPOSER, "한\0새벽", null);

        BusinessException e = assertThrows(BusinessException.class, () -> MusicTrack.create(OWNER, ARTIST, DETAILS, List.of(line)));
        assertEquals(MusicErrorCode.TRACK_CREDIT_INVALID, e.getErrorCode());
    }

    // ---- 가격

    @Test
    @DisplayName("가격을 정하면 그 버전이 현재 가격이 된다")
    void addsFirstPrice() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());

        MusicTrackPriceVersion price = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        assertEquals(Money.trackPrice(new BigDecimal("1000")), price.getPrice());
        assertEquals(POLICY, price.getPolicyVersionId());
        assertEquals(NOON, price.getEffectiveAt());
        assertEquals(OWNER, price.getCreatedByCreatorId());
        assertEquals(price.getId(), track.getCurrentPriceVersionId());
        assertSame(price, track.currentPrice().get());
    }

    @Test
    @DisplayName("가격을 바꾸면 새 버전이 현재 가격이 되고, 앞 버전은 그대로 남는다")
    void addsNextPrice() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        MusicTrackPriceVersion first = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        MusicTrackPriceVersion second = track.addPrice(Money.trackPrice(new BigDecimal("1500")), POLICY, NOON.plusSeconds(60));

        assertEquals(2, track.getPriceVersions().size());
        assertSame(second, track.currentPrice().get());
        assertEquals(Money.trackPrice(new BigDecimal("1000")), first.getPrice());
        assertEquals(NOON, first.getEffectiveAt());
    }

    @Test
    @DisplayName("지금과 같은 금액을 다시 보내면 버전이 늘지 않고 현재 버전을 돌려준다")
    void ignoresSamePrice() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        MusicTrackPriceVersion first = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        MusicTrackPriceVersion again = track.addPrice(Money.trackPrice(new BigDecimal("1000.00")), POLICY, NOON.plusSeconds(60));

        assertSame(first, again);
        assertEquals(1, track.getPriceVersions().size());
    }

    @Test
    @DisplayName("전에 썼던 금액으로 되돌리면 새 버전을 만든다")
    void returnsToOldPriceWithNewVersion() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        MusicTrackPriceVersion first = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);
        track.addPrice(Money.trackPrice(new BigDecimal("1500")), POLICY, NOON.plusSeconds(60));

        MusicTrackPriceVersion third = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON.plusSeconds(120));

        assertEquals(3, track.getPriceVersions().size());
        assertNotEquals(first.getId(), third.getId());
        assertSame(third, track.currentPrice().get());
    }

    @Test
    @DisplayName("금액이 같아도 가격 정책이 다르면 새 버전을 만든다")
    void addsVersionForNewPolicy() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        track.addPrice(Money.trackPrice(new BigDecimal("1000")), OTHER_POLICY, NOON.plusSeconds(60));

        assertEquals(2, track.getPriceVersions().size());
        assertEquals(OTHER_POLICY, track.currentPrice().get().getPolicyVersionId());
    }

    @Test
    @DisplayName("가격이 없으면 거절하고, 현재 가격과 버전은 그대로다")
    void rejectsMissingPrice() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        MusicTrackPriceVersion first = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        assertThrows(IllegalArgumentException.class, () -> track.addPrice(null, POLICY, NOON.plusSeconds(60)));
        assertEquals(1, track.getPriceVersions().size());
        assertSame(first, track.currentPrice().get());
    }

    @Test
    @DisplayName("시행 시각은 DB가 저장할 수 있는 마이크로초까지만 남긴다")
    void truncatesEffectiveAt() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());

        MusicTrackPriceVersion price = track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, Instant.parse("2026-12-28T03:00:00.123456789Z"));

        assertEquals(Instant.parse("2026-12-28T03:00:00.123456Z"), price.getEffectiveAt());
    }

    @Test
    @DisplayName("서버의 시계가 뒤로 가도 새 버전의 시행 시각은 앞 버전보다 늦다")
    void keepsEffectiveAtIncreasing() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());
        track.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, NOON);

        MusicTrackPriceVersion second = track.addPrice(Money.trackPrice(new BigDecimal("1500")), POLICY, NOON.minusSeconds(60));

        assertEquals(Instant.parse("2026-12-28T03:00:00.000001Z"), second.getEffectiveAt());
        assertSame(second, track.currentPrice().get());
    }

    @Test
    @DisplayName("가격 정책 버전이 없으면 거절한다")
    void rejectsMissingPolicy() {
        MusicTrack track = MusicTrack.create(OWNER, ARTIST, DETAILS, List.of());

        assertThrows(IllegalArgumentException.class, () -> track.addPrice(Money.trackPrice(new BigDecimal("1000")), null, NOON));
    }
}
