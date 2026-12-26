package com.subart.content.common.application;

import java.util.UUID;

// 요청한 사람이 창작자인지 확인하는 포트. 창작자 정보는 user-service가 소유한다.
// 쓰는 쪽은 이 인터페이스만 안다. 구현은 infrastructure의 어댑터가 한다.
public interface CreatorVerifier {

    // 그 식별자가 창작자의 것이면 true.
    boolean isCreator(UUID creatorId);
}
