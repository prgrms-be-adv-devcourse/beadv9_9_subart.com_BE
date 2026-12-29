package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.domain.MusicCreditRole;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 트랙 요청의 어노테이션이 나쁜 값을 거절하는지 본다. 올바른 요청에서 값 하나만 나쁘게 바꿔 넣는다.
class TrackRequestValidationTest {

    private static final UUID ARTIST = UUID.fromString("0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d");
    private static final AiDisclosure AI = AiDisclosure.NOT_DECLARED;
    private static final TrackCreditRequest COMPOSER = new TrackCreditRequest(MusicCreditRole.COMPOSER, "한새벽", null);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // ---- 등록

    @Test
    @DisplayName("등록: 올바른 요청은 통과한다")
    void createAcceptsValidRequest() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", "KR-A40-26-00001", "ko", "folk", "새벽 네 시의 정류장", false, false, AI, List.of(COMPOSER));

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 선택 항목은 보내지 않아도 통과한다")
    void createAcceptsMissingOptionals() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, false, AI, null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 선택 항목은 빈 문자열이어도 통과한다")
    void createAcceptsEmptyOptionals() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", "", "", "", "", true, false, AI, List.of());

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 대표 아티스트가 없으면 거절한다")
    void createRejectsMissingArtist() {
        CreateTrackRequest request = new CreateTrackRequest(null, "첫차", null, null, null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 제목이 없으면 거절한다")
    void createRejectsMissingTitle() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, null, null, null, null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 제목에 보이는 글자가 없으면 거절한다")
    void createRejectsInvisibleTitle() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "\u200B", null, null, null, null, false, false, AI, null);     // 폭 없는 공백

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 제목이 201자면 거절한다")
    void createRejectsTooLongTitle() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "가".repeat(201), null, null, null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 제목에 NUL 문자가 있으면 거절한다")
    void createRejectsNulInTitle() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫\0차", null, null, null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: ISRC의 형식이 틀리면 거절한다")
    void createRejectsMalformedIsrc() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", "KRA40260000", null, null, null, false, false, AI, null);      // 11자

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 언어 태그의 형식이 틀리면 거절한다")
    void createRejectsMalformedLanguage() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, "한국어", null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 언어 태그가 9자면 거절한다")
    void createRejectsTooLongLanguage() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, "zho-Hant1", null, null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 장르 코드의 형식이 틀리면 거절한다")
    void createRejectsMalformedGenre() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, "Rock!", null, false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 가사가 20,001자면 거절한다")
    void createRejectsTooLongLyrics() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, "가".repeat(20_001), false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 가사에 NUL 문자가 있으면 거절한다")
    void createRejectsNulInLyrics() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, "새벽\0", false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 연주곡인지 보내지 않으면 거절한다")
    void createRejectsMissingInst() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, null, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 청소년 유해 표시를 보내지 않으면 거절한다")
    void createRejectsMissingExplicit() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, null, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: AI 창작물 표시를 보내지 않으면 거절한다")
    void createRejectsMissingAiDisclosure() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, false, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    // ---- 크레딧

    @Test
    @DisplayName("크레딧: 51개면 거절한다")
    void rejectsTooManyCredits() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, false, AI, Collections.nCopies(51, COMPOSER));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("크레딧: 목록에 null이 들어 있으면 거절한다")
    void rejectsNullCredit() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, false, AI, Arrays.asList(COMPOSER, null));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("크레딧: 목록 안의 크레딧도 검증한다. 역할이 없으면 거절한다")
    void rejectsCreditWithoutRole() {
        TrackCreditRequest credit = new TrackCreditRequest(null, "한새벽", null);
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, null, false, false, AI, List.of(credit));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("크레딧: 표기 이름이 없으면 거절한다")
    void rejectsCreditWithoutName() {
        assertFalse(validator.validate(new TrackCreditRequest(MusicCreditRole.COMPOSER, null, null)).isEmpty());
    }

    @Test
    @DisplayName("크레딧: 표기 이름에 보이는 글자가 없으면 거절한다")
    void rejectsCreditWithInvisibleName() {
        assertFalse(validator.validate(new TrackCreditRequest(MusicCreditRole.COMPOSER, "\u3164", null)).isEmpty());     // 한글 채움 문자
    }

    @Test
    @DisplayName("크레딧: 표기 이름이 101자면 거절한다")
    void rejectsCreditWithTooLongName() {
        assertFalse(validator.validate(new TrackCreditRequest(MusicCreditRole.COMPOSER, "가".repeat(101), null)).isEmpty());
    }

    @Test
    @DisplayName("등록: 가사에 백스페이스 문자가 있으면 거절한다")
    void createRejectsControlCharacterInLyrics() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, "새벽\b", false, false, AI, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("등록: 가사의 줄바꿈과 탭은 받는다")
    void createAcceptsLineBreakInLyrics() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST, "첫차", null, null, null, "새벽\r\n\t정류장", false, false, AI, null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("크레딧: 표기 이름에 NUL 문자가 있으면 거절한다")
    void rejectsCreditWithNul() {
        assertFalse(validator.validate(new TrackCreditRequest(MusicCreditRole.COMPOSER, "한\0새벽", null)).isEmpty());
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 아무것도 보내지 않아도 통과한다. 보내지 않은 항목은 바꾸지 않는다")
    void updateAcceptsEmptyRequest() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, null, null, null, null, null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: ISRC, 언어, 장르, 가사는 빈 문자열을 보낼 수 있다. 지운다는 뜻이다")
    void updateAcceptsEmptyStrings() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, "", "", "", "", null, null, null, null);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 제목은 빈 문자열로 지울 수 없다")
    void updateRejectsEmptyTitle() {
        UpdateTrackRequest request = new UpdateTrackRequest("", null, null, null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 제목이 201자면 거절한다")
    void updateRejectsTooLongTitle() {
        UpdateTrackRequest request = new UpdateTrackRequest("가".repeat(201), null, null, null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 제목에 NUL 문자가 있으면 거절한다")
    void updateRejectsNulInTitle() {
        UpdateTrackRequest request = new UpdateTrackRequest("첫\0차", null, null, null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: ISRC의 형식이 틀리면 거절한다")
    void updateRejectsMalformedIsrc() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, "ISRC", null, null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 언어 태그의 형식이 틀리면 거절한다")
    void updateRejectsMalformedLanguage() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, "한국어", null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 언어 태그가 9자면 거절한다")
    void updateRejectsTooLongLanguage() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, "zho-Hant1", null, null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 장르 코드의 형식이 틀리면 거절한다")
    void updateRejectsMalformedGenre() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, "Rock!", null, null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 가사가 20,001자면 거절한다")
    void updateRejectsTooLongLyrics() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, "가".repeat(20_001), null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 가사에 NUL 문자가 있으면 거절한다")
    void updateRejectsNulInLyrics() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, "새벽\0", null, null, null, null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 크레딧이 51개면 거절한다")
    void updateRejectsTooManyCredits() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, null, null, null, null, Collections.nCopies(51, COMPOSER));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 크레딧 목록에 null이 들어 있으면 거절한다")
    void updateRejectsNullCredit() {
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, null, null, null, null, Arrays.asList(COMPOSER, null));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("수정: 목록 안의 크레딧도 검증한다")
    void updateRejectsInvalidCredit() {
        TrackCreditRequest credit = new TrackCreditRequest(MusicCreditRole.COMPOSER, "", null);
        UpdateTrackRequest request = new UpdateTrackRequest(null, null, null, null, null, null, null, null, List.of(credit));

        assertFalse(validator.validate(request).isEmpty());
    }

    // ---- 가격

    @Test
    @DisplayName("가격: 100원과 1,000,000원은 통과한다")
    void priceAcceptsLimits() {
        assertTrue(validator.validate(new AddTrackPriceRequest(new BigDecimal("100"))).isEmpty());
        assertTrue(validator.validate(new AddTrackPriceRequest(new BigDecimal("1000000"))).isEmpty());
    }

    @Test
    @DisplayName("가격: 금액이 없으면 거절한다")
    void priceRejectsMissingAmount() {
        assertFalse(validator.validate(new AddTrackPriceRequest(null)).isEmpty());
    }

    @Test
    @DisplayName("가격: 99원은 거절한다")
    void priceRejectsTooLow() {
        assertFalse(validator.validate(new AddTrackPriceRequest(new BigDecimal("99"))).isEmpty());
    }

    @Test
    @DisplayName("가격: 1,000,001원은 거절한다")
    void priceRejectsTooHigh() {
        assertFalse(validator.validate(new AddTrackPriceRequest(new BigDecimal("1000001"))).isEmpty());
    }
}
