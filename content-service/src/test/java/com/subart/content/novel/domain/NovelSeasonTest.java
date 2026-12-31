package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NovelSeasonTest {

    private final NovelSeason first = NovelSeason.create(null, 1, null);
    private final NovelSeason second = NovelSeason.create(null, 2, "겨울 손님");

    // ---- 만들기

    @Test
    @DisplayName("시즌 1은 1화까지 무료로, 시즌 2부터는 무료 회차 없이 시작한다")
    void startsWithDefaultFreeRange() {
        assertEquals(1, first.getFreeThroughEpisodeNo());
        assertEquals(0, second.getFreeThroughEpisodeNo());
    }

    // ---- 무료 범위

    @Test
    @DisplayName("무료 범위의 마지막 회차까지 무료다")
    void knowsFreeEpisodes() {
        first.changeFreeThroughEpisodeNo(3);

        assertTrue(first.isFree(3));
        assertFalse(first.isFree(4));
    }

    @Test
    @DisplayName("시즌 1은 무료 범위를 0으로 둘 수 없다. 1화는 언제나 무료다")
    void firstSeasonKeepsFreeEpisode() {
        BusinessException e = assertThrows(BusinessException.class, () -> first.changeFreeThroughEpisodeNo(0));

        assertEquals(NovelErrorCode.FREE_RANGE_INVALID, e.getErrorCode());
        assertEquals(1, first.getFreeThroughEpisodeNo());
    }

    @Test
    @DisplayName("시즌 2부터는 무료 범위를 0으로 두어 무료 회차를 없앨 수 있다")
    void laterSeasonCanHaveNoFreeEpisode() {
        second.changeFreeThroughEpisodeNo(2);
        second.changeFreeThroughEpisodeNo(0);

        assertFalse(second.isFree(1));
    }

    @Test
    @DisplayName("무료 범위가 음수면 거절한다")
    void rejectsNegativeFreeRange() {
        BusinessException e = assertThrows(BusinessException.class, () -> second.changeFreeThroughEpisodeNo(-1));

        assertEquals(NovelErrorCode.FREE_RANGE_INVALID, e.getErrorCode());
    }

    // ---- 이름

    @Test
    @DisplayName("이름을 바꾸거나 지울 수 있다")
    void renames() {
        second.rename("봄 손님");
        assertEquals("봄 손님", second.getTitle());

        second.rename(null);
        assertNull(second.getTitle());
    }

    @Test
    @DisplayName("이름이 공백뿐이거나 200자를 넘으면 거절한다")
    void rejectsInvalidTitle() {
        BusinessException blank = assertThrows(BusinessException.class, () -> second.rename(" "));
        BusinessException tooLong = assertThrows(BusinessException.class, () -> second.rename("가".repeat(201)));

        assertEquals(NovelErrorCode.SEASON_TITLE_INVALID, blank.getErrorCode());
        assertEquals(NovelErrorCode.SEASON_TITLE_INVALID, tooLong.getErrorCode());
        assertEquals("겨울 손님", second.getTitle());
    }
}
