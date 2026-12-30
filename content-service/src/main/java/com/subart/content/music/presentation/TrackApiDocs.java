package com.subart.content.music.presentation;

// 트랙 API의 OpenAPI 문서에 쓰는 긴 설명과 예시. 컨트롤러가 읽기 쉽게 따로 뺐다.
// 아티스트와 똑같은 것(헤더 설명, 오류의 형식 이름)은 ArtistApiDocs의 것을 쓴다.
final class TrackApiDocs {

    static final String GET_DESCRIPTION = """
        트랙 하나와 현재 가격을 돌려준다.

        - 공개된 트랙(`PUBLISHED`)은 로그인하지 않아도 볼 수 있다.
        - 그 밖의 상태는 소유 창작자만 본다. `creatorId` 헤더에 소유자의 식별자를 넣는다. 다른 사람에게는 없는 트랙과 똑같이 404다.
        - `price`는 현재 가격이다. 아직 정하지 않았으면 `null`이다. `price.id`(가격 버전)와 `price.amount`는 언제나 짝이 맞는다.
        - 소유 창작자의 식별자는 응답에 넣지 않는다.
        """;

    static final String CREATE_DESCRIPTION = """
        요청한 창작자의 트랙을 만든다. 처음 상태는 `DRAFT`이고 소유자만 볼 수 있다.

        **요청한 사람**: `creatorId` 헤더에 창작자의 식별자(숫자)를 넣는다. 로그인 헤더가 정해지기 전까지 쓰는 임시 방식이다.

        **규칙**
        - 대표 아티스트는 요청한 창작자의 아티스트여야 한다.
        - 대표 장르 `genreId`는 하나를 꼭 고른다. `GET /music/genres`에 맞는 장르가 없으면 기타(`etc`)를 고른다.
        - `isrc`, `language`, `lyrics`, `credits`는 선택이다. 빈 문자열은 보내지 않은 것과 같다.
        - 연주곡(`inst`가 `true`)에는 `lyrics`와 `language`를 넣을 수 없다. 연주곡이 아닌데 가사가 없는 것은 괜찮다.
        - 크레딧의 `artistId`는 플랫폼에 있는 아티스트여야 한다. 다른 창작자의 아티스트여도 된다.
        - 가격은 여기서 받지 않는다. 만든 뒤에 `POST /music/tracks/{trackId}/prices`로 정한다.

        **오류는 `code`로 분기한다.** `detail`의 문구는 바뀔 수 있다.
        """;

    static final String UPDATE_DESCRIPTION = """
        트랙의 정보와 크레딧을 고친다. 소유 창작자만 할 수 있다.

        **보낸 항목만 바꾼다.** 보내지 않았거나 `null`인 항목은 그대로 둔다.
        - `isrc`, `language`, `lyrics`: 빈 문자열을 보내면 지운다.
        - `title`, `genreId`: 바꿀 수는 있지만 지울 수 없다.
        - `credits`: 보내면 전체를 그 목록으로 바꾼다. 빈 배열이면 모두 지운다.
        - `inst`: 가사가 있는 트랙을 연주곡으로 바꾸려면 `{"inst": true, "lyrics": "", "language": ""}`처럼 가사와 언어를 함께 지운다.
        - 대표 아티스트와 소유 창작자는 바꿀 수 없다. 가격은 `POST /music/tracks/{trackId}/prices`로 바꾼다.

        **오류는 `code`로 분기한다.** `detail`의 문구는 바뀔 수 있다.
        """;

    static final String ADD_PRICE_DESCRIPTION = """
        트랙의 가격을 정한다. 소유 창작자만 할 수 있다. 정한 가격은 고치지 않고 새 버전을 더한다.

        - 100원 이상 1,000,000원 이하이고 1원 단위다.
        - 요청을 처리한 시각부터 바로 현재 가격이 된다.
        - 지금과 같은 금액을 보내면 새 버전을 만들지 않고 현재 버전을 200으로 돌려준다. 그래서 같은 요청을 다시 보내도 된다.

        **오류는 `code`로 분기한다.** `detail`의 문구는 바뀔 수 있다.
        """;

    static final String OPTIONAL_CREATOR_ID_HEADER = """
        요청한 창작자의 식별자(숫자). 공개된 트랙을 볼 때는 넣지 않아도 된다. 로그인 헤더가 정해지기 전까지 쓰는 임시 헤더다.""";

    static final String EXAMPLE_TRACK_ID = "0193f2a5-3b4c-7d5e-8f60-718293a4b5c6";

    static final String EXAMPLE_BAD_ID = """
        {"detail": "Failed to convert 'trackId' with value: 'abc'", "instance": "/music/tracks/abc", "status": 400, "title": "Bad Request", "code": "BAD_REQUEST"}""";

    static final String EXAMPLE_NOT_FOUND = """
        {"detail": "트랙을 찾을 수 없습니다.", "instance": "/music/tracks/0193f2a5-3b4c-7d5e-8f60-718293a4b5c6", "status": 404, "title": "Not Found", "code": "TRACK_NOT_FOUND"}""";

    static final String EXAMPLE_VALIDATION_FAILED = """
        {"detail": "요청 값이 올바르지 않습니다.", "instance": "/music/tracks", "status": 400, "title": "Bad Request", "code": "VALIDATION_FAILED", "errors": [{"field": "credits[0].displayName", "message": "보이는 글자가 하나 이상 있어야 합니다"}]}""";

    static final String EXAMPLE_INST_LYRICS = """
        {"detail": "연주곡에는 가사와 가사 언어를 넣을 수 없습니다.", "instance": "/music/tracks", "status": 400, "title": "Bad Request", "code": "TRACK_INST_LYRICS_NOT_ALLOWED"}""";

    static final String EXAMPLE_LOGIN_REQUIRED = """
        {"detail": "로그인이 필요합니다.", "instance": "/music/tracks", "status": 401, "title": "Unauthorized", "code": "LOGIN_REQUIRED"}""";

    static final String EXAMPLE_ARTIST_NOT_OWNED = """
        {"detail": "이 아티스트의 소유자만 할 수 있습니다.", "instance": "/music/tracks", "status": 403, "title": "Forbidden", "code": "ARTIST_NOT_OWNED"}""";

    static final String EXAMPLE_ARTIST_NOT_FOUND = """
        {"detail": "아티스트를 찾을 수 없습니다.", "instance": "/music/tracks", "status": 404, "title": "Not Found", "code": "ARTIST_NOT_FOUND"}""";

    static final String EXAMPLE_ISRC_DUPLICATED = """
        {"detail": "같은 ISRC를 쓰는 트랙이 이미 있습니다.", "instance": "/music/tracks", "status": 409, "title": "Conflict", "code": "ISRC_DUPLICATED"}""";

    static final String EXAMPLE_NOT_OWNED = """
        {"detail": "이 트랙의 소유자만 할 수 있습니다.", "instance": "/music/tracks/0193f2a5-3b4c-7d5e-8f60-718293a4b5c6", "status": 403, "title": "Forbidden", "code": "TRACK_NOT_OWNED"}""";

    static final String EXAMPLE_EDIT_CONFLICT = """
        {"detail": "다른 요청이 트랙을 먼저 바꿨습니다. 다시 불러온 뒤 시도해 주세요.", "instance": "/music/tracks/0193f2a5-3b4c-7d5e-8f60-718293a4b5c6", "status": 409, "title": "Conflict", "code": "TRACK_EDIT_CONFLICT"}""";

    static final String EXAMPLE_PRICE_INVALID = """
        {"detail": "트랙 가격은 100원 이상 1,000,000원 이하이고 1원 단위여야 합니다.", "instance": "/music/tracks/0193f2a5-3b4c-7d5e-8f60-718293a4b5c6/prices", "status": 400, "title": "Bad Request", "code": "TRACK_PRICE_INVALID"}""";

    private TrackApiDocs() {
    }
}
