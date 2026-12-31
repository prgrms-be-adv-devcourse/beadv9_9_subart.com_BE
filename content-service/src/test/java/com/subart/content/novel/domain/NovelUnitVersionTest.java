package com.subart.content.novel.domain;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.common.domain.StoredObject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NovelUnitVersionTest {

    private static final Long UNIT = 301L;
    private static final String CHECKSUM = "a".repeat(64);
    private static final StoredObject SOURCE = StoredObject.of("novel/epub/1.epub", CHECKSUM);

    @Test
    @DisplayName("검사를 통과한 원고로 버전을 만든다")
    void creates() {
        NovelUnitVersion version = NovelUnitVersion.create(UNIT, 1, new InspectedEpub(SOURCE, 2048, "3.0", "1", 5200), AiDisclosure.NOT_DECLARED);

        assertEquals(UNIT, version.getUnitId());
        assertEquals(1, version.getVersionNo());
        assertEquals(SOURCE, version.getSource());
        assertEquals(2048, version.getSourceSizeBytes());
        assertEquals("3.0", version.getEpubVersion());
        assertEquals("1", version.getInspectorVersion());
        assertEquals(5200, version.getCharacterCount());
        assertEquals(AiDisclosure.NOT_DECLARED, version.getAiDisclosure());
    }

    @Test
    @DisplayName("파일이 비었거나 글자가 없으면 만들 수 없다")
    void rejectsEmptyFile() {
        InspectedEpub noBytes = new InspectedEpub(SOURCE, 0, "3.0", "1", 5200);
        InspectedEpub noCharacters = new InspectedEpub(SOURCE, 2048, "3.0", "1", 0);

        assertThrows(IllegalArgumentException.class, () -> NovelUnitVersion.create(UNIT, 1, noBytes, AiDisclosure.NOT_DECLARED));
        assertThrows(IllegalArgumentException.class, () -> NovelUnitVersion.create(UNIT, 1, noCharacters, AiDisclosure.NOT_DECLARED));
    }

    @Test
    @DisplayName("회차나 AI 창작물 표시가 없으면 만들 수 없다")
    void rejectsMissingValues() {
        InspectedEpub epub = new InspectedEpub(SOURCE, 2048, "3.0", "1", 5200);

        assertThrows(IllegalArgumentException.class, () -> NovelUnitVersion.create(null, 1, epub, AiDisclosure.NOT_DECLARED));
        assertThrows(IllegalArgumentException.class, () -> NovelUnitVersion.create(UNIT, 0, epub, AiDisclosure.NOT_DECLARED));
        assertThrows(IllegalArgumentException.class, () -> NovelUnitVersion.create(UNIT, 1, epub, null));
    }

    @Test
    @DisplayName("파일의 해시와 AI 표시가 모두 같아야 같은 원고다")
    void knowsSameManuscript() {
        NovelUnitVersion version = NovelUnitVersion.create(UNIT, 1, new InspectedEpub(SOURCE, 2048, "3.0", "1", 5200), AiDisclosure.NOT_DECLARED);

        assertTrue(version.isSameManuscript(CHECKSUM, AiDisclosure.NOT_DECLARED));
        assertFalse(version.isSameManuscript(CHECKSUM, AiDisclosure.DECLARED_AI));
        assertFalse(version.isSameManuscript("b".repeat(64), AiDisclosure.NOT_DECLARED));
    }
}
