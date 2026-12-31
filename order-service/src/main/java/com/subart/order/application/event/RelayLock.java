package com.subart.order.application.event;

// 서버가 여러 대여도 한 대만 이벤트를 보내게 하는 잠금. 두 대가 함께 보내면 같은 결제의 이벤트 순서가 바뀔 수 있다.
// 구현을 바꿀 수 있게(예: Redis) 잠금을 얻고 푸는 방법은 infrastructure에만 둔다
public interface RelayLock {

    // 잠금을 얻으면 task를 실행하고, 끝나거나 실패하면 푼다. 다른 서버가 갖고 있으면 기다리지 않고 그냥 돌아온다.
    // task가 트랜잭션 안에서 실행되는지는 구현마다 다르다. task는 그것에 기대지 않는다
    void runIfAcquired(Runnable task);
}
