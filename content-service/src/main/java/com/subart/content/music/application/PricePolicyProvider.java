package com.subart.content.music.application;

import java.util.UUID;

// 지금 시행 중인 가격 정책의 버전을 알려 주는 포트. 가격 정책은 policy-service가 소유한다.
// 가격 버전마다 어떤 정책으로 정한 가격인지를 함께 남긴다.
public interface PricePolicyProvider {

    // 지금 시행 중인 정책 버전의 식별자. policy-service policy_versions.id
    UUID currentVersionId();
}
