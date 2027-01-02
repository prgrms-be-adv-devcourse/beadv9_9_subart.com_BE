package com.subart.content.novel.presentation.event;

// 다시 시도해도 처리할 수 없는 이벤트. 이 예외가 나면 바로 .dlt 토픽으로 간다
class RejectedEventException extends RuntimeException {

    RejectedEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
