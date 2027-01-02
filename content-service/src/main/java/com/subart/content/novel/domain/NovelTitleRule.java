package com.subart.content.novel.domain;

import com.subart.content.common.domain.ControlCharacters;
import com.subart.content.common.domain.VisibleCharacters;

// 작품, 시즌, 회차의 제목이 함께 지키는 규칙. 어겼을 때의 오류 코드는 쓰는 엔터티가 정한다.
public final class NovelTitleRule {

    public static final int MAX_LENGTH = 200;       // 컬럼의 길이와 같다. 요청 검증과 DB 테스트도 이 값을 쓴다

    private NovelTitleRule() {
    }

    // 보이는 글자가 하나 이상 있고, 200자를 넘지 않고, 줄바꿈과 탭이 아닌 제어 문자가 없다.
    static boolean isValid(String title) {
        return title != null && VisibleCharacters.existIn(title) && title.length() <= MAX_LENGTH && !ControlCharacters.existIn(title);
    }
}
