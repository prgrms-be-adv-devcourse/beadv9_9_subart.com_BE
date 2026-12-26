package com.subart.content.common.presentation;

// 요청한 사람을 알리는 헤더의 이름.
// 로그인 헤더가 팀에서 정해지기 전까지 쓰는 임시 이름이다. 게이트웨이가 채워 주지 않으므로 부르는 쪽이 값을 직접 넣는다.
// 컨트롤러는 @RequestHeader UUID creatorId로 받는다. 매개변수 이름이 헤더 이름이 되므로 아래 값과 같아야 한다.
public final class RequesterHeader {

    public static final String CREATOR_ID = "creatorId";    // 요청한 창작자의 식별자(UUID)

    private RequesterHeader() {
    }
}
