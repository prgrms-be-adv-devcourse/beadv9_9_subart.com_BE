package com.subart.content.common.domain;

import java.util.regex.Pattern;

// 문자열에 받지 않는 제어 문자가 있는지 본다. 백스페이스(U+0008)처럼 화면에 그려지지 않고 기기를 움직이는 데 쓰던 문자다.
// 줄바꿈(\n, \r)과 탭(\t)도 제어 문자이지만 가사와 소개에 쓰므로 받는다.
// NUL(U+0000)은 PostgreSQL의 문자열이 담지 못해서, 막지 않으면 저장할 때 실패한다.
public final class ControlCharacters {

    // 받지 않는 제어 문자가 하나도 없는 문자열의 형식. 요청 검증도 이 형식을 쓴다.
    // \P{Cc}는 "제어 문자가 아닌 글자"다. 거기에 줄바꿈과 탭을 더했다.
    public static final String FREE_FORMAT = "[\\P{Cc}\\r\\n\\t]*";

    private static final Pattern FREE = Pattern.compile(FREE_FORMAT);

    private ControlCharacters() {
    }

    public static boolean existIn(String value) {
        return !FREE.matcher(value).matches();
    }
}
