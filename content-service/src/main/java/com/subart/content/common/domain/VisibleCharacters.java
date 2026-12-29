package com.subart.content.common.domain;

import java.util.regex.Pattern;

// 화면에 보이는 글자가 있는지 본다. 활동명처럼 사람이 읽는 이름에 쓴다. 요청 검증과 domain이 같은 기준을 쓴다.
public final class VisibleCharacters {

    // 문자(L), 숫자(N), 문장부호(P), 기호(S)만 보이는 글자로 친다.
    // 공백, 제어 문자, 서식 문자(폭 없는 공백 U+200B 등), 결합 문자는 그것만으로는 보이지 않는다.
    // 문자나 기호로 분류되지만 빈칸으로 보이는 다섯 개는 뺀다. 한글 채움 문자 넷(U+115F, U+1160, U+3164, U+FFA0)과 점자 빈칸(U+2800)이다.
    private static final Pattern VISIBLE =
        Pattern.compile("[\\p{L}\\p{N}\\p{P}\\p{S}&&[^\\x{115F}\\x{1160}\\x{3164}\\x{FFA0}\\x{2800}]]");

    private VisibleCharacters() {
    }

    public static boolean existIn(String value) {
        return VISIBLE.matcher(value).find();
    }
}
