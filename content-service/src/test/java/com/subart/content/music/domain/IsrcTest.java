package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IsrcTest {

    @Test
    @DisplayName("하이픈 없는 12자 ISRC를 그대로 받는다")
    void acceptsCompactForm() {
        assertThat(new Isrc("USRC17607839").getValue()).isEqualTo("USRC17607839");
    }

    @Test
    @DisplayName("하이픈이 섞인 표기는 하이픈을 없애고 저장한다")
    void normalizesHyphenatedForm() {
        assertThat(new Isrc("US-RC1-76-07839").getValue()).isEqualTo("USRC17607839");
    }

    @Test
    @DisplayName("표기가 달라도 같은 코드면 같은 값이다")
    void equalsByNormalizedValue() {
        assertThat(new Isrc("US-RC1-76-07839")).isEqualTo(new Isrc("USRC17607839"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "USRC1760783", "USRC176078390", "1SRC17607839", "USRC1760783A", "US-RC1-76-0783"})
    @DisplayName("형식에 맞지 않으면 거부한다")
    void rejectsInvalidForm(String value) {
        BusinessException e = assertThrows(BusinessException.class, () -> new Isrc(value));
        assertEquals(MusicErrorCode.ISRC_INVALID, e.getErrorCode());
    }
}
