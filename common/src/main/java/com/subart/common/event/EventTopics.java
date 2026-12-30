package com.subart.common.event;

// Kafka 토픽의 이름. <보내는 서비스>.<주제>로 짓는다.
// 키가 같은 메시지끼리만 보낸 순서대로 읽힌다
public final class EventTopics {

    // 회차를 내렸거나 다시 공개했다. 키는 unitId
    public static final String NOVEL_UNIT = "content.novel-unit";

    // 결제 확정과 환불. 키는 paymentId
    public static final String PAYMENT = "order.payment";

    // 대여 이용권의 생성, 복원, 회수. 키는 rentalEntitlementId
    public static final String ENTITLEMENT = "order.entitlement";

    // 처리하지 못해 잠시 뒤 다시 시도할 메시지를 두는 토픽은 원래 이름 뒤에 이 글자를 붙인다. 받는 서비스가 만들고 자기만 읽는다
    public static final String RETRY_SUFFIX = ".retry";

    // 끝내 처리하지 못한 메시지를 모으는 토픽은 원래 이름 뒤에 이 글자를 붙인다
    public static final String DEAD_LETTER_SUFFIX = ".dlt";

    // 토픽마다의 파티션 수. 보내는 서비스와 받는 서비스가 같은 값으로 만든다.
    // 키가 같은 메시지는 같은 파티션으로 간다. 나중에 바꾸면 같은 키가 다른 파티션으로 가서 순서가 한 번 어긋날 수 있다
    public static final int PARTITIONS = 3;

    private EventTopics() {
    }
}
