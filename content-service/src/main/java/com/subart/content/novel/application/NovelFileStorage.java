package com.subart.content.novel.application;

import org.springframework.core.io.Resource;

// 원고 파일을 두는 곳. 지금은 이 서버의 폴더이고 나중에 S3로 바꾼다(ND-02).
// 쓰는 쪽은 이 인터페이스만 안다. 구현은 infrastructure가 하고, S3로 바꿀 때 그 구현만 바뀐다.
public interface NovelFileStorage {

    // 파일 키(StoredObject.objectKey)로 저장해 둔 파일을 찾는다.
    // 그 키의 파일이 없으면 IllegalStateException을 던진다. DB에는 있는데 파일이 없는 것은 요청이 아니라 서버의 문제다.
    Resource load(String objectKey);
}
