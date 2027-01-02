package com.subart.content.novel.domain;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.StoredObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 공개, 예약, 내리기의 상태 전이는 저장된 회차와 버전의 id가 필요해서 NovelUnitPublicationTest에서 본다.
class NovelUnitTest {

    private static final Long SEASON = 201L;
    private static final Money PRICE = Money.rentalPrice(new BigDecimal("700"));

    @Test
    @DisplayName("회차를 만들면 작성 중이고 공개 버전과 시각이 없다")
    void createsDraft() {
        NovelUnit unit = NovelUnit.create(SEASON, 2, "두 번째 밤", PRICE);

        assertEquals(SEASON, unit.getSeasonId());
        assertEquals(2, unit.getEpisodeNo());
        assertEquals("두 번째 밤", unit.getTitle());
        assertEquals(PRICE, unit.getRentalPrice());
        assertEquals(NovelPublicationStatus.DRAFT, unit.getStatus());
        assertNull(unit.getPublishedVersionId());
        assertNull(unit.getScheduledAt());
        assertNull(unit.getPublishedAt());
    }

    @Test
    @DisplayName("작성 중인 회차는 무료 범위 밖에 있어도 팔지 않는다")
    void doesNotRentDraft() {
        NovelSeason season = NovelSeason.create(null, 1, null);

        assertFalse(NovelUnit.create(SEASON, 2, "두 번째 밤", PRICE).isRentable(season));
    }

    @Test
    @DisplayName("시즌이 없거나 번호가 0이면 만들 수 없다")
    void rejectsMissingSeasonOrNumber() {
        assertThrows(IllegalArgumentException.class, () -> NovelUnit.create(null, 1, "첫 손님", PRICE));
        assertThrows(IllegalArgumentException.class, () -> NovelUnit.create(SEASON, 0, "첫 손님", PRICE));
    }

    // ---- 제목

    @Test
    @DisplayName("제목을 바꾼다")
    void renames() {
        NovelUnit unit = NovelUnit.create(SEASON, 1, "첫 손님", PRICE);

        unit.rename("첫 번째 손님");

        assertEquals("첫 번째 손님", unit.getTitle());
    }

    @Test
    @DisplayName("제목이 공백뿐이거나 200자를 넘으면 거절한다")
    void rejectsInvalidTitle() {
        NovelUnit unit = NovelUnit.create(SEASON, 1, "첫 손님", PRICE);

        BusinessException blank = assertThrows(BusinessException.class, () -> unit.rename(" "));
        BusinessException tooLong = assertThrows(BusinessException.class, () -> unit.rename("가".repeat(201)));

        assertEquals(NovelErrorCode.UNIT_TITLE_INVALID, blank.getErrorCode());
        assertEquals(NovelErrorCode.UNIT_TITLE_INVALID, tooLong.getErrorCode());
        assertEquals("첫 손님", unit.getTitle());
    }

    // ---- 대여 가격과 썸네일

    @Test
    @DisplayName("가격은 바꿀 수 있지만 지울 수 없다")
    void changesPrice() {
        NovelUnit unit = NovelUnit.create(SEASON, 1, "첫 손님", PRICE);

        unit.changeRentalPrice(Money.rentalPrice(new BigDecimal("500")));

        assertThrows(IllegalArgumentException.class, () -> unit.changeRentalPrice(null));
        assertEquals(new BigDecimal("500.00"), unit.getRentalPrice().getAmount());
    }

    @Test
    @DisplayName("썸네일을 바꾸고 뗀다")
    void changesThumbnail() {
        NovelUnit unit = NovelUnit.create(SEASON, 1, "첫 손님", PRICE);

        unit.changeThumbnail(StoredObject.of("novel/thumbnail/1.png", "a".repeat(64)));
        assertEquals("novel/thumbnail/1.png", unit.getThumbnail().getObjectKey());

        unit.changeThumbnail(null);
        assertNull(unit.getThumbnail());
    }
}
