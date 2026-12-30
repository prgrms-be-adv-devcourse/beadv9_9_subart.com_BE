package com.subart.content.music.infrastructure;

import com.subart.content.music.application.PricePolicyProvider;
import org.springframework.stereotype.Component;

// 임시 구현. 언제나 같은 정책 버전을 돌려준다.
// policy-service에 정책 버전을 주는 API가 아직 없다. API가 생기면 그것을 부르는 어댑터로 바꾼다. 쓰는 쪽은 바뀌지 않는다.
@Component
class TemporaryPricePolicyProvider implements PricePolicyProvider {

    // DB가 매기는 번호는 1부터라 0은 진짜 정책 버전과 겹치지 않는다. 가격 버전은 고칠 수 없으므로 출시 전에 이 값이 든 개발 데이터를 비운다.
    private static final Long TEMPORARY_VERSION = 0L;

    @Override
    public Long currentVersionId() {
        return TEMPORARY_VERSION;
    }
}
