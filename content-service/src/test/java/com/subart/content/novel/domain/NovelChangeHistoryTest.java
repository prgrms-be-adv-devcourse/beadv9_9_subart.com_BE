package com.subart.content.novel.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NovelChangeHistoryTest {

    private static final UUID REQUEST = UUID.fromString("0b9b7a52-5a0f-4c1e-8a55-0d6d7c1f2a33");

    @Test
    @DisplayName("작가가 작품의 제목을 바꾼 이력을 만든다")
    void recordsCreatorChange() {
        NovelChangeHistory history = NovelChangeHistory.record(NovelHistoryTarget.SERIES, 101L, NovelHistoryAction.UPDATED,
            "{\"title\":\"달빛 여관\"}", "{\"title\":\"별빛 여관\"}", ChangedBy.creator(7L), REQUEST);

        assertEquals(NovelHistoryTarget.SERIES, history.getTargetType());
        assertEquals(101L, history.getTargetId());
        assertEquals(NovelHistoryAction.UPDATED, history.getAction());
        assertEquals("{\"title\":\"달빛 여관\"}", history.getBeforeData());
        assertEquals("{\"title\":\"별빛 여관\"}", history.getAfterData());
        assertEquals(NovelHistoryActor.CREATOR, history.getActorType());
        assertEquals(7L, history.getActorUserId());
        assertNull(history.getReason());
        assertEquals(REQUEST, history.getCorrelationId());
    }

    @Test
    @DisplayName("바뀌기 전 값과 바뀐 뒤 값이 모두 없으면 만들 수 없다")
    void rejectsMissingData() {
        assertThrows(IllegalArgumentException.class, () -> NovelChangeHistory.record(
            NovelHistoryTarget.SERIES, 101L, NovelHistoryAction.UPDATED, null, null, ChangedBy.creator(7L), REQUEST));
    }

    @Test
    @DisplayName("대상이나 요청 번호가 없으면 만들 수 없다")
    void rejectsMissingTargetOrRequest() {
        assertThrows(IllegalArgumentException.class, () -> NovelChangeHistory.record(
            NovelHistoryTarget.SERIES, null, NovelHistoryAction.CREATED, null, "{}", ChangedBy.creator(7L), REQUEST));
        assertThrows(IllegalArgumentException.class, () -> NovelChangeHistory.record(
            NovelHistoryTarget.SERIES, 101L, NovelHistoryAction.CREATED, null, "{}", ChangedBy.creator(7L), null));
    }

    // ---- 누가 했는지

    @Test
    @DisplayName("관리자가 한 일에는 이유가 있어야 한다. 공백뿐인 이유도 거절한다")
    void adminNeedsReason() {
        assertEquals("저작권 신고", ChangedBy.admin(9L, "저작권 신고").reason());
        assertThrows(IllegalArgumentException.class, () -> ChangedBy.admin(9L, null));
        assertThrows(IllegalArgumentException.class, () -> ChangedBy.admin(9L, "  "));
    }

    @Test
    @DisplayName("자동 작업에는 사람의 id가 없고, 사람이 한 일에는 있어야 한다")
    void onlySystemHasNoUser() {
        assertNull(ChangedBy.system().userId());
        assertThrows(IllegalArgumentException.class, () -> new ChangedBy(NovelHistoryActor.SYSTEM, 7L, null));
        assertThrows(IllegalArgumentException.class, () -> ChangedBy.creator(null));
        assertThrows(IllegalArgumentException.class, () -> ChangedBy.member(null));
        assertThrows(IllegalArgumentException.class, () -> ChangedBy.admin(null, "저작권 신고"));
    }
}
