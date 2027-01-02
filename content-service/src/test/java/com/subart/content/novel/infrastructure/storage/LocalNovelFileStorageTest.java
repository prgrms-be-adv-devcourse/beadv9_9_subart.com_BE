package com.subart.content.novel.infrastructure.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 원고 폴더(임시 폴더)에 파일을 직접 두고 파일 키로 찾는다.
class LocalNovelFileStorageTest {

    private static final byte[] EPUB = "샘플 원고".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDir;

    private LocalNovelFileStorage storage;

    @BeforeEach
    void putFile() throws Exception {
        Path root = tempDir.resolve("novel-files");
        Files.createDirectories(root.resolve("novel/epub"));
        Files.write(root.resolve("novel/epub/sample-9002.epub"), EPUB);
        Files.write(tempDir.resolve("outside.epub"), EPUB);      // 원고 폴더 밖의 파일

        storage = new LocalNovelFileStorage(new NovelStorageProperties(root));
    }

    @Test
    @DisplayName("파일 키는 원고 폴더 아래의 경로다. 넣어 둔 파일을 그대로 돌려준다")
    void loadsFileByKey() throws Exception {
        Resource file = storage.load("novel/epub/sample-9002.epub");

        assertArrayEquals(EPUB, file.getContentAsByteArray());
        assertEquals(EPUB.length, file.contentLength());
    }

    @Test
    @DisplayName("그 키의 파일이 없으면 IllegalStateException이다")
    void rejectsMissingFile() {
        assertThrows(IllegalStateException.class, () -> storage.load("novel/epub/sample-9999.epub"));
    }

    @Test
    @DisplayName("폴더를 가리키는 키는 파일이 아니라서 거절한다")
    void rejectsDirectory() {
        assertThrows(IllegalStateException.class, () -> storage.load("novel/epub"));
    }

    @Test
    @DisplayName("원고 폴더 밖을 가리키는 키는 파일이 있어도 읽지 않는다")
    void rejectsKeyOutsideRoot() {
        assertThrows(IllegalStateException.class, () -> storage.load("../outside.epub"));
    }

    // ---- 상대 경로의 기준이 되는 폴더

    @Test
    @DisplayName("저장소의 뿌리에서 실행하면 그 폴더가 기준이다")
    void findsRepositoryRootFromItself() throws Exception {
        Path repository = tempDir.resolve("repository");
        Files.createDirectories(repository);
        Files.createFile(repository.resolve("settings.gradle"));

        assertEquals(repository, LocalNovelFileStorage.repositoryRoot(repository));
    }

    @Test
    @DisplayName("모듈 폴더에서 실행해도 settings.gradle이 있는 위 폴더가 기준이다")
    void findsRepositoryRootFromModuleFolder() throws Exception {
        Path repository = tempDir.resolve("repository");
        Path module = repository.resolve("content-service");
        Files.createDirectories(module);
        Files.createFile(repository.resolve("settings.gradle"));

        assertEquals(repository, LocalNovelFileStorage.repositoryRoot(module));
    }
}
