package com.subart.content.novel.infrastructure.storage;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

// 원고 파일을 두는 로컬 폴더의 설정. 값은 config-server의 config-repo/content-service.yml(content.novel.storage)에 있다.
// 코드에 기본값을 두지 않는다. 값이 없으면 서버가 시작하지 않는다. S3로 바꾸면 이 설정은 버킷 이름 등으로 바뀐다.
@Validated
@ConfigurationProperties("content.novel.storage")
record NovelStorageProperties(
    @NotNull Path localDir      // 원고 파일의 뿌리 폴더. 파일 키가 이 폴더 아래의 경로다. 상대 경로면 저장소의 뿌리에서 시작한다
) {
}
