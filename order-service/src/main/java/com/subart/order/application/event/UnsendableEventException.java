package com.subart.order.application.event;

// 이벤트 자체의 문제라 다시 보내도 실패한다. 너무 크거나 메시지로 바꿀 수 없을 때다
public class UnsendableEventException extends RuntimeException {

    public UnsendableEventException(Throwable cause) {
        super(cause.toString(), cause);
    }
}
