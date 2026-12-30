package com.subart.common.error;

// 서비스가 내는 오류 하나. 서비스마다 enum으로 구현한다.
// 예: enum MusicErrorCode implements ErrorCode { PRIOR_RELEASE_ACK_REQUIRED(ErrorCategory.CONFLICT, "…"); }
public interface ErrorCode {

    String code();              // 응답의 code. 대문자와 밑줄. 프런트와 다른 서비스가 이 값으로 분기하므로 한 번 정하면 바꾸지 않는다

    ErrorCategory category();   // 오류의 종류. 응답의 상태 코드가 여기서 정해진다

    String message();           // 기본 설명. 응답의 detail로 나간다

    // 메시지 처리 중에 오류가 났을 때의 구분. 기본값은 다시 시도하지 않는 REJECTED다.
    // 이미 처리된 중복은 DUPLICATE로, 먼저 올 요청을 기다리면 되는 오류는 RETRY로 서비스마다 재정의한다
    default MessageFailureKind messageFailureKind() {
        return MessageFailureKind.REJECTED;
    }
}
