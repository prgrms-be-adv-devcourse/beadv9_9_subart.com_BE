package com.subart.content.novel.domain;

// 데이터를 바꾼 쪽. 변경 이력에 적는다. 종류마다 꼭 있어야 하는 값이 다르므로 아래 정적 메서드로 만든다.
public record ChangedBy(
    NovelHistoryActor type,
    Long userId,                // 일을 한 사람. user-service users.id. SYSTEM이면 없다
    String reason               // 이유. 관리자가 했으면 필수
) {

    // 관리자의 이유는 요청 검증이 먼저 막는다. 그래서 여기서 어긋나면 부르는 코드의 잘못이다.
    public ChangedBy {
        if (type == null)
            throw new IllegalArgumentException("일을 한 쪽의 종류가 없음");
        if ((type == NovelHistoryActor.SYSTEM) != (userId == null))
            throw new IllegalArgumentException("SYSTEM이면 사람의 id가 없고, 그 밖에는 있어야 함: " + type);
        if (type == NovelHistoryActor.ADMIN && (reason == null || reason.isBlank()))
            throw new IllegalArgumentException("관리자가 한 일에 이유가 없음");
    }

    public static ChangedBy creator(Long userId) {
        return new ChangedBy(NovelHistoryActor.CREATOR, userId, null);
    }

    public static ChangedBy member(Long userId) {
        return new ChangedBy(NovelHistoryActor.MEMBER, userId, null);
    }

    public static ChangedBy admin(Long userId, String reason) {
        return new ChangedBy(NovelHistoryActor.ADMIN, userId, reason);
    }

    // 예약 공개 같은 자동 작업
    public static ChangedBy system() {
        return new ChangedBy(NovelHistoryActor.SYSTEM, null, null);
    }
}
