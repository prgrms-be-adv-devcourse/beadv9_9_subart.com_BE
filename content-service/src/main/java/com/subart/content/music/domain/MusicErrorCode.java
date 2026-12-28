package com.subart.content.music.domain;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;

// 음악 도메인의 오류 코드. 응답의 code로 나가므로 한 번 내보낸 이름은 바꾸지 않는다.
// 음악만 쓰는 것을 둔다. content-service의 도메인이 함께 쓰는 것은 ContentErrorCode에, 모든 서비스가 쓰는 것은 CommonErrorCode에 있다.
public enum MusicErrorCode implements ErrorCode {

    ARTIST_NOT_FOUND(ErrorCategory.NOT_FOUND, "아티스트를 찾을 수 없습니다."),
    ARTIST_NAME_DUPLICATED(ErrorCategory.CONFLICT, "같은 활동명의 아티스트가 이미 있습니다."),
    ARTIST_NOT_OWNED(ErrorCategory.FORBIDDEN, "이 아티스트의 소유자만 할 수 있습니다."),
    ARTIST_NAME_INVALID(ErrorCategory.INVALID, "활동명은 보이는 글자가 하나 이상 있어야 하고 100자를 넘을 수 없습니다."),
    ARTIST_GENRE_LIMIT_EXCEEDED(ErrorCategory.INVALID, "장르는 중복 없이 최대 3개까지 고를 수 있습니다."),
    GENRE_NOT_SELECTABLE(ErrorCategory.INVALID, "고를 수 없는 장르입니다."),
    GENRE_CODE_INVALID(ErrorCategory.INVALID, "장르 코드의 형식이 올바르지 않습니다."),
    TRACK_NOT_FOUND(ErrorCategory.NOT_FOUND, "트랙을 찾을 수 없습니다."),
    TRACK_NOT_OWNED(ErrorCategory.FORBIDDEN, "이 트랙의 소유자만 할 수 있습니다."),
    TRACK_EDIT_CONFLICT(ErrorCategory.CONFLICT, "다른 요청이 트랙을 먼저 바꿨습니다. 다시 불러온 뒤 시도해 주세요."),
    TRACK_TITLE_INVALID(ErrorCategory.INVALID, "제목은 보이는 글자가 하나 이상 있어야 하고 200자를 넘을 수 없습니다."),
    TRACK_LYRICS_INVALID(ErrorCategory.INVALID, "가사는 20,000자를 넘을 수 없습니다."),
    TRACK_INST_LYRICS_NOT_ALLOWED(ErrorCategory.INVALID, "연주곡에는 가사와 가사 언어를 넣을 수 없습니다."),
    TRACK_CREDIT_INVALID(ErrorCategory.INVALID, "크레딧은 50개까지이고, 표기 이름이 올바르며 같은 역할과 이름이 겹치지 않아야 합니다."),
    TRACK_CREDIT_ARTIST_NOT_FOUND(ErrorCategory.INVALID, "크레딧이 가리키는 아티스트를 찾을 수 없습니다."),
    TRACK_PRICE_INVALID(ErrorCategory.INVALID, "트랙 가격은 100원 이상 1,000,000원 이하이고 1원 단위여야 합니다."),
    ISRC_INVALID(ErrorCategory.INVALID, "ISRC의 형식이 올바르지 않습니다."),
    ISRC_DUPLICATED(ErrorCategory.CONFLICT, "같은 ISRC를 쓰는 트랙이 이미 있습니다.");

    private final ErrorCategory category;
    private final String message;

    MusicErrorCode(ErrorCategory category, String message) {
        this.category = category;
        this.message = message;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public ErrorCategory category() {
        return category;
    }

    @Override
    public String message() {
        return message;
    }
}
