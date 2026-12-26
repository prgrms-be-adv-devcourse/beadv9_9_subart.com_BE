package com.subart.content.music.presentation;

// 아티스트 API의 OpenAPI 문서에 쓰는 긴 설명과 예시. 컨트롤러가 읽기 쉽게 따로 뺐다.
// 예시의 오류 본문은 실제 응답과 같은 모양이다(README "공통 오류 응답").
final class ArtistApiDocs {

    static final String PROBLEM_JSON = "application/problem+json";

    static final String GET_DESCRIPTION = """
        아티스트 하나를 돌려준다. 로그인하지 않아도 부를 수 있다.

        - 게이트웨이(8080)와 content-service(8082)에서 같은 경로로 부른다.
        - 없는 식별자면 404이고 `code`는 `ARTIST_NOT_FOUND`다.
        - 소유 창작자의 식별자는 응답에 넣지 않는다.
        """;

    static final String CREATE_DESCRIPTION = """
        요청한 창작자의 아티스트(활동명)를 만든다. 창작자 한 명이 아티스트를 여럿 가질 수 있다.

        **누가 부르나**: 창작자. 요청한 창작자가 새 아티스트의 소유자가 되고, 소유자는 나중에 바뀌지 않는다.

        **요청한 사람**: `creatorId` 헤더에 창작자의 식별자(UUID)를 넣는다. 로그인 헤더가 정해지기 전까지 쓰는 임시 방식이다.
        값을 확인하는 곳이 없으므로 개발 단계에서만 쓴다.

        **규칙**
        - 활동명은 1~100자다. 같은 창작자 안에서 겹칠 수 없고, 다른 창작자와는 겹쳐도 된다.
        - 장르는 비워 둘 수 있다. 넣는다면 최대 3개이고 같은 코드를 두 번 넣을 수 없다.
        - 장르 코드는 `GET /music/genres`가 돌려주는 `code`만 쓸 수 있다.
        - 프로필 이미지는 아직 받지 않는다. 응답의 `profileImageKey`는 `null`이다.

        **오류는 `code`로 분기한다.** `detail`의 문구는 바뀔 수 있다.
        """;

    static final String UPDATE_DESCRIPTION = """
        아티스트를 고친다. 소유 창작자만 할 수 있다.

        **요청한 사람**: 등록과 같이 `creatorId` 헤더에 창작자의 식별자(UUID)를 넣는다. 아티스트의 소유자와 다르면 403이다.

        **보낸 항목만 바꾼다.** 보내지 않았거나 `null`인 항목은 그대로 둔다. 빈 본문(`{}`)이면 아무것도 바꾸지 않고 지금 상태를 돌려준다.
        - `name`: 1~100자다. 같은 창작자의 다른 아티스트와 겹칠 수 없다. 지금 이름을 그대로 보내도 된다.
        - `bio`: 보낸 값으로 바꾼다. `null`로 지울 수는 없다.
        - `genreCodes`: 보내면 장르 전체를 그 목록으로 바꾼다. 빈 배열이면 모두 지운다. 최대 3개이고 같은 코드를 두 번 넣을 수 없다.
          새로 넣는 코드는 `GET /music/genres`가 돌려주는 `code`여야 한다. 이미 붙어 있던 장르는 그 뒤에 꺼졌더라도 그대로 둘 수 있다.
        - 소유 창작자는 바꿀 수 없다.

        **오류는 `code`로 분기한다.** `detail`의 문구는 바뀔 수 있다.
        """;

    static final String CREATOR_ID_HEADER = """
        요청한 창작자의 식별자(UUID). 로그인 헤더가 정해지기 전까지 쓰는 임시 헤더다. \
        이름은 대소문자를 가리지 않는다. 없으면 401(`LOGIN_REQUIRED`)이다.""";

    static final String EXAMPLE_ARTIST_ID = "0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d";
    static final String EXAMPLE_CREATOR_ID = "0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77";

    static final String EXAMPLE_BAD_ID = """
        {"detail": "Failed to convert 'artistId' with value: 'abc'", "instance": "/music/artists/abc", "status": 400, "title": "Bad Request", "code": "BAD_REQUEST"}""";

    static final String EXAMPLE_NOT_FOUND = """
        {"detail": "아티스트를 찾을 수 없습니다.", "instance": "/music/artists/0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d", "status": 404, "title": "Not Found", "code": "ARTIST_NOT_FOUND"}""";

    static final String EXAMPLE_VALIDATION_FAILED = """
        {"detail": "요청 값이 올바르지 않습니다.", "instance": "/music/artists", "status": 400, "title": "Bad Request", "code": "VALIDATION_FAILED", "errors": [{"field": "name", "message": "공백일 수 없습니다"}]}""";

    static final String EXAMPLE_NAME_INVALID = """
        {"detail": "활동명은 공백이 아닌 1~100자여야 합니다.", "instance": "/music/artists/0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d", "status": 400, "title": "Bad Request", "code": "ARTIST_NAME_INVALID"}""";

    static final String EXAMPLE_GENRE_LIMIT_EXCEEDED = """
        {"detail": "장르는 중복 없이 최대 3개까지 고를 수 있습니다.", "instance": "/music/artists", "status": 400, "title": "Bad Request", "code": "ARTIST_GENRE_LIMIT_EXCEEDED"}""";

    static final String EXAMPLE_GENRE_NOT_SELECTABLE = """
        {"detail": "고를 수 없는 장르입니다: synthwave", "instance": "/music/artists", "status": 400, "title": "Bad Request", "code": "GENRE_NOT_SELECTABLE"}""";

    static final String EXAMPLE_LOGIN_REQUIRED = """
        {"detail": "로그인이 필요합니다.", "instance": "/music/artists", "status": 401, "title": "Unauthorized", "code": "LOGIN_REQUIRED"}""";

    static final String EXAMPLE_CREATOR_REQUIRED = """
        {"detail": "창작자만 할 수 있습니다.", "instance": "/music/artists", "status": 403, "title": "Forbidden", "code": "CREATOR_REQUIRED"}""";

    static final String EXAMPLE_NOT_OWNED = """
        {"detail": "이 아티스트의 소유자만 할 수 있습니다.", "instance": "/music/artists/0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d", "status": 403, "title": "Forbidden", "code": "ARTIST_NOT_OWNED"}""";

    static final String EXAMPLE_NAME_DUPLICATED = """
        {"detail": "같은 활동명의 아티스트가 이미 있습니다.", "instance": "/music/artists", "status": 409, "title": "Conflict", "code": "ARTIST_NAME_DUPLICATED"}""";

    private ArtistApiDocs() {
    }
}
