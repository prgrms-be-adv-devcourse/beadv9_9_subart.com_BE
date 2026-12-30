package com.subart.content.common.infrastructure;

import com.subart.content.common.application.CreatorVerifier;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Set;

// 창작자인지 user-service에 묻는다.
@Component
class UserServiceCreatorVerifier implements CreatorVerifier {

    private final WebClient webClient;

    UserServiceCreatorVerifier(WebClient.Builder builder, ReactorLoadBalancerExchangeFilterFunction loadBalancer) {
        this.webClient = builder.baseUrl("http://user-service").filter(loadBalancer).build();
    }

    // 목 데이터. 1번과 2번만 창작자로 본다. 조회 API(#156)가 나오면 findCreator의 답으로 바꾼다.
    @Override
    public boolean isCreator(Long creatorId) {
        return Set.of(1L, 2L).contains(creatorId);
    }

    // user-service에 보낼 요청의 형식. API가 나올 때까지 부르는 곳이 없다.
    CreatorResponse findCreator(Long memberId) {
        return webClient.get()
            .uri("/internal/members/{memberId}/creator", memberId)
            .retrieve()
            .bodyToMono(CreatorResponse.class)
            .block(Duration.ofSeconds(3));
    }

    record CreatorResponse(Long creatorId, boolean active) {
    }
}
