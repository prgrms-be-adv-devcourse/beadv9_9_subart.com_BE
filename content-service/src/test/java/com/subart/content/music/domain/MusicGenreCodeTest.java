package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 장르 코드의 형식. 소문자로 시작하고 소문자, 숫자, 밑줄만 쓰며 2~40자다.
class MusicGenreCodeTest {

    @ParameterizedTest
    @ValueSource(strings = {"rock", "indie_rock", "rnb_soul", "ab", "a1", "k_pop_2"})
    @DisplayName("형식에 맞는 코드를 그대로 받는다")
    void acceptsValidCode(String value) {
        assertThat(new MusicGenreCode(value).getValue()).isEqualTo(value);
    }

    @Test
    @DisplayName("40자까지 받고 41자는 받지 않는다")
    void limitsLength() {
        assertThat(new MusicGenreCode("a".repeat(40)).getValue()).hasSize(40);
        assertInvalid("a".repeat(41));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "a", "Rock", "ROCK", "1rock", "_rock", "indie-rock", "indie rock", "rock!", "록", " rock", "rock "})
    @DisplayName("형식에 맞지 않으면 GENRE_CODE_INVALID로 거부한다")
    void rejectsInvalidCode(String value) {
        assertInvalid(value);
    }

    @Test
    @DisplayName("값이 같으면 같은 코드다")
    void equalsByValue() {
        assertThat(new MusicGenreCode("rock")).isEqualTo(new MusicGenreCode("rock"));
        assertThat(new MusicGenreCode("rock")).hasSameHashCodeAs(new MusicGenreCode("rock"));
        assertThat(new MusicGenreCode("rock")).isNotEqualTo(new MusicGenreCode("folk"));
    }

    private static void assertInvalid(String value) {
        assertThatThrownBy(() -> new MusicGenreCode(value))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(MusicErrorCode.GENRE_CODE_INVALID));
    }
}
