package com.subart.content.novel.infrastructure.storage;

import com.subart.content.novel.application.NovelFileStorage;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

// 원고 파일을 이 서버의 폴더에서 읽는다. 파일 키가 뿌리 폴더 아래의 경로다. 예: novel/epub/sample-9002.epub
// S3를 쓸 수 있게 되면 이 클래스를 S3 구현으로 바꾼다(ND-02). 서버가 여러 대면 폴더를 함께 쓰지 못하므로 배포 전에 바꿔야 한다.
@Component
class LocalNovelFileStorage implements NovelFileStorage {

    private final Path root;

    LocalNovelFileStorage(NovelStorageProperties properties) {
        this.root = repositoryRoot(Path.of("").toAbsolutePath()).resolve(properties.localDir()).normalize();
    }

    // 설정이 상대 경로일 때 기준으로 삼는 폴더. 실행한 폴더에서 위로 올라가며 settings.gradle이 있는 폴더(저장소의 뿌리)를 찾는다.
    // ./gradlew bootRun은 content-service 폴더에서, IntelliJ는 저장소의 뿌리에서 실행한다. 어느 쪽이든 같은 폴더를 보게 한다.
    // 저장소 밖에서 실행하면(jar만 따로 띄울 때) 실행한 폴더를 그대로 쓴다. 설정이 절대 경로면 이 폴더는 쓰이지 않는다.
    static Path repositoryRoot(Path workingDir) {
        for (Path dir = workingDir; dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve("settings.gradle")))
                return dir;
        }
        return workingDir;
    }

    @Override
    public Resource load(String objectKey) {
        Path file = root.resolve(objectKey).normalize();
        if (!file.startsWith(root))     // 키에 ../ 가 섞여 뿌리 폴더 밖을 가리키면 읽지 않는다
            throw new IllegalStateException("원고 폴더 밖을 가리키는 파일 키: " + objectKey);
        if (!Files.isRegularFile(file))
            throw new IllegalStateException("원고 폴더에 파일이 없음: " + objectKey);
        return new FileSystemResource(file);
    }
}
