package com.subart.common.error;

// 오류의 종류. domain과 application은 HTTP를 모르므로 종류만 고른다.
// 종류를 상태 코드로 바꾸는 일은 web 패키지가 한다(괄호 안이 바뀌는 상태 코드).
public enum ErrorCategory {
    INVALID,            // 입력값이나 요청이 규칙에 맞지 않는다 (400)
    UNAUTHENTICATED,    // 로그인이 필요하다 (401)
    FORBIDDEN,          // 역할이나 소유자가 아니다 (403)
    NOT_FOUND,          // 대상이 없다 (404)
    CONFLICT,           // 지금 상태에서는 할 수 없다 (409)
    RATE_LIMITED,       // 한도를 넘었다 (429)
    UNAVAILABLE         // 필요한 다른 서비스가 답하지 못한다 (503)
}
