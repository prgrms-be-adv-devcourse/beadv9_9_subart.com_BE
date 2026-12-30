package com.subart.common.error;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    @Test
    @DisplayName("재정의하지 않은 오류 코드는 REJECTED다")
    void defaultsToRejected() {
        assertThat(CommonErrorCode.VALIDATION_FAILED.messageFailureKind()).isEqualTo(MessageFailureKind.REJECTED);
    }

    @Test
    @DisplayName("오류 코드가 재정의하면 그 구분을 돌려준다")
    void returnsOverriddenKind() {
        assertThat(DuplicateCode.ALREADY_DONE.messageFailureKind()).isEqualTo(MessageFailureKind.DUPLICATE);
    }

    // 테스트에서만 쓰는 오류 코드. 서비스가 중복을 뜻하는 코드를 정하는 방식을 흉내 낸다
    private enum DuplicateCode implements ErrorCode {
        ALREADY_DONE;

        @Override
        public String code() {
            return name();
        }

        @Override
        public ErrorCategory category() {
            return ErrorCategory.CONFLICT;
        }

        @Override
        public String message() {
            return "이미 처리했습니다.";
        }

        @Override
        public MessageFailureKind messageFailureKind() {
            return MessageFailureKind.DUPLICATE;
        }
    }
}
