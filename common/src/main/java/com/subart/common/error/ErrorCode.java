package com.subart.common.error;

// 서비스가 내는 오류 하나. 서비스마다 enum으로 구현한다.
// 예: enum MusicErrorCode implements ErrorCode { PRIOR_RELEASE_ACK_REQUIRED(ErrorCategory.CONFLICT, "…"); }
public interface ErrorCode {

    String code();              // 응답의 code. 대문자와 밑줄. 프런트와 다른 서비스가 이 값으로 분기하므로 한 번 정하면 바꾸지 않는다

    ErrorCategory category();   // 오류의 종류. 응답의 상태 코드가 여기서 정해진다

    String message();           // 기본 설명. 응답의 detail로 나간다

    // 메시지 처리 중에 오류가 났을 때의 구분. 중복을 뜻하는 코드는 DUPLICATE로, 순서가 바뀌어 온 것을 뜻하는 코드는 RETRY로 서비스마다 재정의한다
    default MessageFailureKind messageFailureKind() {
        return MessageFailureKind.REJECTED;
    }
}
