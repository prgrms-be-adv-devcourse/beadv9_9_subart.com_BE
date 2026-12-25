package com.subart.common.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BusinessExceptionTest {

    @Test
    @DisplayName("설명을 주지 않으면 오류 코드의 기본 설명을 쓴다")
    void usesDefaultMessageOfErrorCode() {
        BusinessException ex = new BusinessException(CommonErrorCode.VALIDATION_FAILED);

        assertThat(ex.getErrorCode()).isEqualTo(CommonErrorCode.VALIDATION_FAILED);
        assertThat(ex.getMessage()).isEqualTo("요청 값이 올바르지 않습니다.");
    }

    @Test
    @DisplayName("설명을 따로 주면 그 설명을 쓴다")
    void usesGivenDetail() {
        BusinessException ex = new BusinessException(CommonErrorCode.VALIDATION_FAILED, "장르는 최대 3개까지 고를 수 있습니다.");

        assertThat(ex.getErrorCode()).isEqualTo(CommonErrorCode.VALIDATION_FAILED);
        assertThat(ex.getMessage()).isEqualTo("장르는 최대 3개까지 고를 수 있습니다.");
    }

    @Test
    @DisplayName("오류 코드 없이는 만들 수 없다")
    void rejectsNullErrorCode() {
        assertThatThrownBy(() -> new BusinessException(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BusinessException(null, "설명")).isInstanceOf(NullPointerException.class);
    }
}
