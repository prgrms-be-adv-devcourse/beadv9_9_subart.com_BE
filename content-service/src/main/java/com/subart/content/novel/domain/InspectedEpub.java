package com.subart.content.novel.domain;

import com.subart.content.common.domain.StoredObject;

// 검사를 통과해 저장한 EPUB 파일 하나. 회차 버전을 만들 때 넘긴다. 값은 모두 서버가 파일에서 구하고, 규칙은 NovelUnitVersion이 검사한다.
public record InspectedEpub(
    StoredObject source,        // 저장한 파일의 키와 해시
    long sizeBytes,             // 파일 크기(바이트)
    String epubVersion,         // EPUB 규격 판. 예: 3.0
    String inspectorVersion,    // 검사한 규칙의 판
    int characterCount          // 본문 글자 수(공백 포함)
) {
}
