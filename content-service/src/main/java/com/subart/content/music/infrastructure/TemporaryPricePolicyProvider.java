package com.subart.content.music.infrastructure;

import com.subart.content.music.application.PricePolicyProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

// 임시 구현. 언제나 같은 정책 버전을 돌려준다.
// policy-service에 정책 버전을 주는 API가 아직 없다. API가 생기면 그것을 부르는 어댑터로 바꾼다. 쓰는 쪽은 바뀌지 않는다.
@Component
class TemporaryPricePolicyProvider implements PricePolicyProvider {

    // 임시로 정한 값임을 알아볼 수 있게 했다. 가격 버전은 고칠 수 없으므로 출시 전에 이 값이 든 개발 데이터를 비운다.
    private static final UUID TEMPORARY_VERSION = UUID.fromString("00000000-0000-7000-8000-000000000001");

    @Override
    public UUID currentVersionId() {
        return TEMPORARY_VERSION;
    }
}
