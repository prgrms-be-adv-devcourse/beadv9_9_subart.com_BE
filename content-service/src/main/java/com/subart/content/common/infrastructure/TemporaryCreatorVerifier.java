package com.subart.content.common.infrastructure;

import com.subart.content.common.application.CreatorVerifier;
import org.springframework.stereotype.Component;

import java.util.UUID;

// 임시 구현. 모든 요청자를 창작자로 본다.
// user-service에 창작자 확인 API가 아직 없다. API가 생기면 그것을 부르는 어댑터로 바꾼다. 쓰는 쪽은 바뀌지 않는다.
@Component
class TemporaryCreatorVerifier implements CreatorVerifier {

    @Override
    public boolean isCreator(UUID creatorId) {
        return true;
    }
}
