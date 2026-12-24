package com.subart.content.common.presentation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HealthControllerTest {

    @Test
    @DisplayName("서비스 이름과 UP 상태를 돌려준다")
    void returnsServiceNameAndUp() {
        HealthController.HealthResponse response = new HealthController("content-service").health();

        assertThat(response.service()).isEqualTo("content-service");
        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.checkedAt()).isNotNull();
    }
}
