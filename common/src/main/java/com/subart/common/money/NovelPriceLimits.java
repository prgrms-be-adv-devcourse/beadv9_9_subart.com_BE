package com.subart.common.money;

// 소설 가격의 한도(원). 할인하기 전의 가격이다. 여러 서비스가 같은 값을 쓰도록 common에 둔다.
// 할인과 쿠폰은 MVP에서 제외했고 앞으로 구체화한다. 할인 뒤에 최소 얼마를 받을지도 그때 정한다.
public final class NovelPriceLimits {

    // @Min과 @Max에 쓰려면 컴파일할 때 정해져 있어야 해서 config-server가 아니라 여기 둔다.
    // 바꾸면 novel_unit의 CHECK도 마이그레이션으로 함께 바꾸고, 이 값을 쓰는 서비스를 모두 다시 빌드한다.
    public static final long MIN_RENTAL = 100;          // 회차 대여 가격 하한
    public static final long MAX_RENTAL = 1_000;        // 회차 대여 가격 상한

    private NovelPriceLimits() {
    }
}
