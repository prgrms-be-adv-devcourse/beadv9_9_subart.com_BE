package com.subart.content.novel.application.view;

import org.springframework.core.io.Resource;

// 독자에게 보낼 회차의 본문. 공개된 버전의 EPUB 파일이다.
public record NovelUnitContentView(
    Long unitVersionId,     // 보내는 버전. 뷰어가 읽던 위치를 저장할 때 함께 보낸다
    Resource file           // EPUB 파일
) {
}
