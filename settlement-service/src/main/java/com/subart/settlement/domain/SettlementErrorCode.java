package com.subart.settlement.domain;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;
import com.subart.common.error.MessageFailureKind;

// 정산 도메인의 오류 코드. 응답의 code로 나가므로 한 번 내보낸 이름은 바꾸지 않는다.
// 모든 서비스가 함께 쓰는 것은 CommonErrorCode에 있다
public enum SettlementErrorCode implements ErrorCode {

    ALLOCATION_CONFLICT(ErrorCategory.CONFLICT, "같은 주문 항목이 다른 금액, 매출 유형 또는 매출 인식 시각으로 이미 배분되었습니다."),
    SETTLEMENT_PERIOD_NOT_ENDED(ErrorCategory.INVALID, "아직 끝나지 않은 달은 정산할 수 없습니다."),
    MONTHLY_SETTLEMENT_NOT_FOUND(ErrorCategory.NOT_FOUND, "월 정산서를 찾을 수 없습니다."),
    MONTHLY_SETTLEMENT_NOT_CONFIRMABLE(ErrorCategory.CONFLICT, "집계 중(DRAFT)인 월 정산서만 확정할 수 있습니다."),
    // 환불 이벤트가 결제 확정보다 먼저 왔을 수 있다. 배분이 만들어진 뒤 다시 시도하면 된다
    ALLOCATION_NOT_FOUND(ErrorCategory.NOT_FOUND, "그 주문 항목의 배분을 찾을 수 없습니다.", MessageFailureKind.RETRY),
    REFUND_HOLD_NOT_ALLOWED(ErrorCategory.CONFLICT, "지급 중이거나 지급이 끝났거나 이미 무효가 된 배분은 보류할 수 없습니다."),
    // 환불 거절이 환불 요청보다 먼저 왔을 수 있다. 보류가 걸린 뒤 다시 시도하면 된다
    REFUND_HOLD_NOT_FOUND(ErrorCategory.NOT_FOUND, "그 환불로 건 지급 보류를 찾을 수 없습니다.", MessageFailureKind.RETRY),
    REFUND_FAILED_AFTER_PAYOUT(ErrorCategory.CONFLICT, "이 배분을 빼고 지급한 정산서입니다. 환불 실패에 따른 재지급은 아직 지원하지 않습니다.");

    private final ErrorCategory category;
    private final String message;
    private final MessageFailureKind messageFailureKind;

    SettlementErrorCode(ErrorCategory category, String message) {
        this(category, message, MessageFailureKind.REJECTED);
    }

    SettlementErrorCode(ErrorCategory category, String message, MessageFailureKind messageFailureKind) {
        this.category = category;
        this.message = message;
        this.messageFailureKind = messageFailureKind;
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

    @Override
    public MessageFailureKind messageFailureKind() {
        return messageFailureKind;
    }
}
