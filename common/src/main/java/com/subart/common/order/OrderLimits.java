package com.subart.common.order;

// 주문과, 주문이 부르는 서비스가 함께 지키는 한도.
public final class OrderLimits {

    // 한 주문에 담을 수 있는 회차 수. 회차 조회 API(content-service)도 한 번에 이만큼까지 받는다.
    // @Size에 쓰려면 컴파일할 때 정해져 있어야 해서 config-server가 아니라 여기 둔다.
    // 바꾸면 이 값을 쓰는 서비스를 모두 다시 빌드한다. 늘릴 때는 content-service를 먼저 배포한다.
    public static final int MAX_UNITS = 50;

    private OrderLimits() {
    }
}
