package com.subart.content.novel.domain;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;
import com.subart.common.error.MessageFailureKind;

// 소설 도메인의 오류 코드. 응답의 code로 나가므로 한 번 내보낸 이름은 바꾸지 않는다.
// 소설만 쓰는 것을 둔다. content-service의 도메인이 함께 쓰는 것은 ContentErrorCode에, 모든 서비스가 쓰는 것은 CommonErrorCode에 있다.
public enum NovelErrorCode implements ErrorCode {

    SERIES_TITLE_INVALID(ErrorCategory.INVALID, "작품 제목은 보이는 글자가 하나 이상 있어야 하고 200자를 넘을 수 없습니다."),
    SERIES_DESCRIPTION_INVALID(ErrorCategory.INVALID, "작품 소개는 2,000자를 넘을 수 없습니다."),
    SERIES_TAG_INVALID(ErrorCategory.INVALID, "태그는 중복 없이 최대 10개까지 고를 수 있습니다."),
    SERIES_EDIT_CONFLICT(ErrorCategory.CONFLICT, "다른 요청이 작품을 먼저 바꿨습니다. 다시 불러온 뒤 시도해 주세요."),
    SEASON_TITLE_INVALID(ErrorCategory.INVALID, "시즌 이름은 보이는 글자가 하나 이상 있어야 하고 200자를 넘을 수 없습니다."),
    FREE_RANGE_INVALID(ErrorCategory.INVALID, "무료 범위는 시즌 1이면 1화 이상, 그 밖의 시즌이면 0화 이상이어야 합니다."),
    UNIT_NOT_FOUND(ErrorCategory.NOT_FOUND, "회차를 찾을 수 없습니다."),
    UNIT_TITLE_INVALID(ErrorCategory.INVALID, "회차 제목은 보이는 글자가 하나 이상 있어야 하고 200자를 넘을 수 없습니다."),
    UNIT_NUMBER_CONFLICT(ErrorCategory.CONFLICT, "다른 요청이 같은 번호의 회차를 먼저 만들었습니다. 다시 시도해 주세요."),
    UNIT_EDIT_CONFLICT(ErrorCategory.CONFLICT, "다른 요청이 회차를 먼저 바꿨습니다. 다시 불러온 뒤 시도해 주세요."),
    UNIT_VERSION_NOT_FOUND(ErrorCategory.NOT_FOUND, "이 회차에 없는 원고 버전입니다."),
    UNIT_NOT_PUBLISHABLE(ErrorCategory.CONFLICT, "지금 상태에서는 공개하거나 예약할 수 없는 회차입니다."),
    UNIT_NOT_SCHEDULED(ErrorCategory.CONFLICT, "공개를 예약한 회차가 아닙니다."),
    UNIT_NOT_PUBLISHED(ErrorCategory.CONFLICT, "공개된 회차가 아닙니다."),
    SCHEDULED_AT_NOT_FUTURE(ErrorCategory.INVALID, "예약한 공개 시각은 지금보다 뒤여야 합니다."),
    RENTAL_PRICE_INVALID(ErrorCategory.INVALID, "대여 가격은 100원 이상 1,000원 이하이고 1원 단위여야 합니다."),
    RENTAL_REQUIRED(ErrorCategory.FORBIDDEN, "유효한 대여가 없습니다. 대여한 뒤에 읽을 수 있습니다."),
    RENTAL_NOT_STARTED(ErrorCategory.FORBIDDEN, "대여 기간이 아직 시작하지 않았습니다. 잠시 뒤 다시 시도해 주세요."),
    RENTAL_EXPIRED(ErrorCategory.FORBIDDEN, "대여 기간이 끝났습니다. 다시 대여한 뒤에 읽을 수 있습니다."),
    RENTAL_SUSPENDED(ErrorCategory.FORBIDDEN, "환불을 처리하고 있어 읽을 수 없습니다."),
    READING_ELIGIBILITY_NOT_FOUND(ErrorCategory.NOT_FOUND, "열람 자격을 찾을 수 없습니다.");

    private final ErrorCategory category;
    private final String message;

    NovelErrorCode(ErrorCategory category, String message) {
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

    // 이용권을 회수하거나 되돌리는 이벤트가 생성 이벤트보다 먼저 왔을 때만 잠시 뒤 다시 시도한다. 나머지는 다시 해도 같다
    @Override
    public MessageFailureKind messageFailureKind() {
        return this == READING_ELIGIBILITY_NOT_FOUND ? MessageFailureKind.RETRY : MessageFailureKind.REJECTED;
    }
}
