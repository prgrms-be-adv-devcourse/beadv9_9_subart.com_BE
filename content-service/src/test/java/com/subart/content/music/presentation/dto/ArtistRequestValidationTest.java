package com.subart.content.music.presentation.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 아티스트 요청의 어노테이션이 나쁜 값을 거절하는지 본다. 올바른 요청에서 값 하나만 나쁘게 바꿔 넣는다.
class ArtistRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // ---- 등록

    @Test
    @DisplayName("등록: 올바른 요청은 통과한다")
    void createAcceptsValidRequest() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤의 포크", List.of("folk", "jazz"));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 활동명이 없으면 거절한다")
    void createRejectsMissingName() {
        CreateArtistRequest request = new CreateArtistRequest(null, "늦은 밤의 포크", List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 활동명에 보이는 글자가 없으면 거절한다")
    void createRejectsInvisibleName() {
        CreateArtistRequest request = new CreateArtistRequest("\u200B", "늦은 밤의 포크", List.of("folk"));     // 폭 없는 공백

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 활동명이 101자면 거절한다")
    void createRejectsTooLongName() {
        CreateArtistRequest request = new CreateArtistRequest("가".repeat(101), "늦은 밤의 포크", List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 활동명에 NUL 문자가 있으면 거절한다")
    void createRejectsNulInName() {
        CreateArtistRequest request = new CreateArtistRequest("새벽\0라디오", "늦은 밤의 포크", List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 소개가 1,001자면 거절한다")
    void createRejectsTooLongBio() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "가".repeat(1001), List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 소개에 NUL 문자가 있으면 거절한다")
    void createRejectsNulInBio() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤\0", List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 소개에 백스페이스 문자가 있으면 거절한다")
    void createRejectsControlCharacterInBio() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤\b", List.of("folk"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 소개의 줄바꿈과 탭은 받는다")
    void createAcceptsLineBreakInBio() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤의 포크\r\n\t서울", List.of("folk"));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 장르가 4개면 거절한다")
    void createRejectsTooManyGenres() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤의 포크", List.of("folk", "jazz", "rock", "pop"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 장르 코드의 형식이 틀리면 거절한다")
    void createRejectsMalformedGenre() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤의 포크", List.of("Rock!"));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 장르 목록에 null이 들어 있으면 거절한다")
    void createRejectsNullGenre() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 라디오", "늦은 밤의 포크", Arrays.asList("folk", null));

        assertFalse(validator.validate(request).isEmpty());
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 아무것도 보내지 않아도 통과한다. 보내지 않은 항목은 바꾸지 않는다")
    void updateAcceptsEmptyRequest() {
        UpdateArtistRequest request = new UpdateArtistRequest(null, null, null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 활동명에 보이는 글자가 없으면 거절한다")
    void updateRejectsInvisibleName() {
        UpdateArtistRequest request = new UpdateArtistRequest("\u200B", null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 활동명에 NUL 문자가 있으면 거절한다")
    void updateRejectsNulInName() {
        UpdateArtistRequest request = new UpdateArtistRequest("새벽\0라디오", null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 소개가 1,001자면 거절한다")
    void updateRejectsTooLongBio() {
        UpdateArtistRequest request = new UpdateArtistRequest(null, "가".repeat(1001), null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 장르가 4개면 거절한다")
    void updateRejectsTooManyGenres() {
        UpdateArtistRequest request = new UpdateArtistRequest(null, null, List.of("folk", "jazz", "rock", "pop"));

        assertFalse(validator.validate(request).isEmpty());
    }
}
