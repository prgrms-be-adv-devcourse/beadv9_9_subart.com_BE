package com.subart.content.music.domain;

// 문자열에 NUL 문자(U+0000)가 있는지 본다. PostgreSQL의 문자열은 NUL을 담지 못해서, 막지 않으면 저장할 때 실패한다.
final class NulCharacter {

    private NulCharacter() {
    }

    static boolean existIn(String value) {
        return value.indexOf('\0') >= 0;
    }
}
