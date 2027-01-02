package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.StoredObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 시즌을 고치는 메서드는 저장해서 생긴 시즌의 id를 받으므로 NovelSeriesPersistenceTest에서 본다. 시즌의 규칙은 NovelSeasonTest에 있다.
class NovelSeriesTest {

    private static final Long CREATOR = 7L;
    private static final Long FANTASY = 1L;
    private static final Long ROMANCE = 4L;

    // ---- 만들기

    @Test
    @DisplayName("작품을 만들면 1화까지 무료인 시즌 1이 함께 생긴다")
    void createsWithFirstSeason() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", "산속 여관의 이야기"), List.of(2L, 9L));

        assertEquals("달빛 여관", series.getTitle());
        assertEquals("산속 여관의 이야기", series.getDescription());
        assertEquals(FANTASY, series.getGenreId());
        assertEquals(NovelSerializationStatus.ONGOING, series.getSerializationStatus());
        assertFalse(series.isExplicit());
        assertEquals(Set.of(2L, 9L), series.getTagIds());
        assertEquals(1, series.getSeasons().size());
        assertEquals(1, series.getSeasons().get(0).getSeasonNo());
        assertEquals(1, series.getSeasons().get(0).getFreeThroughEpisodeNo());
        assertNull(series.getSeasons().get(0).getTitle());
    }

    @Test
    @DisplayName("주인이 없으면 만들 수 없다")
    void rejectsMissingOwner() {
        assertThrows(IllegalArgumentException.class, () -> NovelSeries.create(null, details("달빛 여관", null), List.of()));
    }

    @Test
    @DisplayName("작품을 만든 창작자만 주인이다")
    void knowsOwner() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        assertTrue(series.isOwnedBy(7L));
        assertFalse(series.isOwnedBy(8L));
        assertFalse(series.isOwnedBy(null));
    }

    // ---- 작품 정보

    @Test
    @DisplayName("작품 정보를 바꾼다. 소개는 지울 수 있다")
    void updatesInfo() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", "산속 여관의 이야기"), List.of());

        series.updateInfo(new NovelSeriesDetails("별빛 여관", null, ROMANCE, NovelSerializationStatus.COMPLETED, true));

        assertEquals("별빛 여관", series.getTitle());
        assertNull(series.getDescription());
        assertEquals(ROMANCE, series.getGenreId());
        assertEquals(NovelSerializationStatus.COMPLETED, series.getSerializationStatus());
        assertTrue(series.isExplicit());
    }

    @Test
    @DisplayName("제목이 공백뿐이면 거절한다")
    void rejectsBlankTitle() {
        assertError(NovelErrorCode.SERIES_TITLE_INVALID, details("   ", null));
    }

    @Test
    @DisplayName("제목이 폭 없는 공백뿐이면 거절한다")
    void rejectsInvisibleTitle() {
        assertError(NovelErrorCode.SERIES_TITLE_INVALID, details("\u200B", null));
    }

    @Test
    @DisplayName("제목은 200자까지 받고 201자는 거절한다")
    void limitsTitleLength() {
        assertEquals(200, NovelSeries.create(CREATOR, details("가".repeat(200), null), List.of()).getTitle().length());
        assertError(NovelErrorCode.SERIES_TITLE_INVALID, details("가".repeat(201), null));
    }

    @Test
    @DisplayName("소개는 2,000자까지 받고 2,001자는 거절한다")
    void limitsDescriptionLength() {
        assertEquals(2000, NovelSeries.create(CREATOR, details("달빛 여관", "가".repeat(2000)), List.of()).getDescription().length());
        assertError(NovelErrorCode.SERIES_DESCRIPTION_INVALID, details("달빛 여관", "가".repeat(2001)));
    }

    @Test
    @DisplayName("대표 장르가 없으면 만들 수 없다")
    void rejectsMissingGenre() {
        NovelSeriesDetails noGenre = new NovelSeriesDetails("달빛 여관", null, null, NovelSerializationStatus.ONGOING, false);

        assertThrows(IllegalArgumentException.class, () -> NovelSeries.create(CREATOR, noGenre, List.of()));
    }

    @Test
    @DisplayName("소개가 규칙에 어긋나면 제목도 바뀌지 않는다")
    void changesNothingWhenOneIsInvalid() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        assertThrows(BusinessException.class, () -> series.updateInfo(details("별빛 여관", "가".repeat(2001))));

        assertEquals("달빛 여관", series.getTitle());
    }

    // ---- 태그

    @Test
    @DisplayName("태그를 통째로 바꾸고, 빈 목록이면 모두 뗀다")
    void changesTags() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of(1L, 2L));

        series.changeTags(List.of(2L, 3L));
        assertEquals(Set.of(2L, 3L), series.getTagIds());

        series.changeTags(List.of());
        assertTrue(series.getTagIds().isEmpty());
    }

    @Test
    @DisplayName("태그는 10개까지 받고 11개는 거절한다")
    void limitsTags() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L));

        BusinessException e = assertThrows(BusinessException.class,
            () -> series.changeTags(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L, 11L)));

        assertEquals(NovelErrorCode.SERIES_TAG_INVALID, e.getErrorCode());
        assertEquals(10, series.getTagIds().size());
    }

    @Test
    @DisplayName("같은 태그를 두 번 넣으면 거절한다")
    void rejectsDuplicateTags() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        BusinessException e = assertThrows(BusinessException.class, () -> series.changeTags(List.of(1L, 1L)));

        assertEquals(NovelErrorCode.SERIES_TAG_INVALID, e.getErrorCode());
    }

    // ---- 표지

    @Test
    @DisplayName("표지를 바꾼다")
    void changesCover() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        series.changeCover(StoredObject.of("novel/cover/1.png", "a".repeat(64)));

        assertEquals("novel/cover/1.png", series.getCover().getObjectKey());
    }

    @Test
    @DisplayName("표지는 없어도 되고, 올린 표지를 뗄 수 있다")
    void allowsMissingCover() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());
        assertNull(series.getCover());

        series.changeCover(StoredObject.of("novel/cover/1.png", "a".repeat(64)));
        series.changeCover(null);

        assertNull(series.getCover());
    }

    // ---- 시즌 더하기

    @Test
    @DisplayName("시즌의 번호는 차례로 이어지고 시즌 2부터는 무료 회차 없이 시작한다")
    void addsSeasons() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        NovelSeason second = series.addSeason("겨울 손님");
        NovelSeason third = series.addSeason(null);

        assertEquals(2, second.getSeasonNo());
        assertEquals("겨울 손님", second.getTitle());
        assertEquals(0, second.getFreeThroughEpisodeNo());
        assertEquals(3, third.getSeasonNo());
        assertEquals(3, series.getSeasons().size());
    }

    @Test
    @DisplayName("시즌 이름이 규칙에 어긋나면 시즌이 더해지지 않는다")
    void addsNothingWhenSeasonTitleIsInvalid() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        BusinessException e = assertThrows(BusinessException.class, () -> series.addSeason(" "));

        assertEquals(NovelErrorCode.SEASON_TITLE_INVALID, e.getErrorCode());
        assertEquals(1, series.getSeasons().size());
    }

    @Test
    @DisplayName("이 작품의 시즌이 아니면 고칠 수 없다")
    void rejectsSeasonOfOtherSeries() {
        NovelSeries series = NovelSeries.create(CREATOR, details("달빛 여관", null), List.of());

        assertThrows(IllegalArgumentException.class, () -> series.renameSeason(999L, "겨울 손님"));
    }

    private static NovelSeriesDetails details(String title, String description) {
        return new NovelSeriesDetails(title, description, FANTASY, NovelSerializationStatus.ONGOING, false);
    }

    private static void assertError(NovelErrorCode expected, NovelSeriesDetails details) {
        BusinessException e = assertThrows(BusinessException.class, () -> NovelSeries.create(CREATOR, details, List.of()));
        assertEquals(expected, e.getErrorCode());
    }
}
