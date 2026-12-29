package com.subart.content.common.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlCharactersTest {

    @Test
    @DisplayName("줄바꿈과 탭이 아닌 제어 문자를 찾는다")
    void findsControlCharacters() {
        assertTrue(ControlCharacters.existIn("첫\0차"));          // NUL
        assertTrue(ControlCharacters.existIn("첫\b차"));          // 백스페이스
        assertTrue(ControlCharacters.existIn("첫\u001B차"));      // ESC
        assertTrue(ControlCharacters.existIn("첫\u007F차"));      // DEL
        assertTrue(ControlCharacters.existIn("첫\u0085차"));      // 옛 장비의 줄바꿈(NEL)
    }

    @Test
    @DisplayName("처음과 끝, 줄바꿈 뒤에 있어도 찾는다")
    void findsControlCharactersAnywhere() {
        assertTrue(ControlCharacters.existIn("\b첫차"));
        assertTrue(ControlCharacters.existIn("첫차\b"));
        assertTrue(ControlCharacters.existIn("새벽 네 시의\n정류장\b"));
    }

    @Test
    @DisplayName("줄바꿈과 탭은 받는다")
    void allowsLineBreaksAndTabs() {
        assertFalse(ControlCharacters.existIn("새벽 네 시의\n정류장"));
        assertFalse(ControlCharacters.existIn("새벽 네 시의\r\n정류장"));     // 윈도의 줄바꿈
        assertFalse(ControlCharacters.existIn("후렴\t새벽 네 시의 정류장"));
    }

    @Test
    @DisplayName("한글, 이모지, 빈 문자열에는 제어 문자가 없다")
    void allowsOrdinaryText() {
        assertFalse(ControlCharacters.existIn("새벽 라디오 No.1!"));
        assertFalse(ControlCharacters.existIn("👩‍🚀🎧"));     // 앞의 이모지는 보이지 않는 이음 문자(U+200D)로 이어져 있다
        assertFalse(ControlCharacters.existIn(""));
    }
}
