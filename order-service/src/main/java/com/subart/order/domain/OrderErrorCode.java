package com.subart.order.domain;

import com.subart.common.error.ErrorCategory;
import com.subart.common.error.ErrorCode;

// 주문 패키지의 오류 코드. 응답의 code로 나가므로 한 번 내보낸 이름은 바꾸지 않는다.
public enum OrderErrorCode implements ErrorCode {

    ORDER_NOT_FOUND(ErrorCategory.NOT_FOUND, "주문을 찾을 수 없습니다."),
    ORDER_ITEM_NOT_FOUND(ErrorCategory.NOT_FOUND, "주문에 없는 항목이 있습니다."),
    ORDER_STATUS_CONFLICT(ErrorCategory.CONFLICT, "주문 상태가 결제 결과와 일치하지 않습니다."),
    CART_ITEM_DUPLICATED(ErrorCategory.CONFLICT, "이미 장바구니에 담은 회차입니다."),
    UNIT_NOT_FOR_SALE(ErrorCategory.CONFLICT, "주문할 수 없는 회차가 있습니다."),
    UNIT_LOOKUP_FAILED(ErrorCategory.UNAVAILABLE, "회차 정보를 확인하지 못했습니다. 잠시 뒤 다시 시도해 주세요."),
    UNIT_ALREADY_RENTED(ErrorCategory.CONFLICT, "이미 대여 중인 회차가 있습니다."),
    ORDER_PAYMENT_IN_PROGRESS(ErrorCategory.CONFLICT, "같은 회차가 든 다른 주문의 결제를 확인하고 있습니다. 잠시 뒤 다시 시도해 주세요."),
    ORDER_STATUS_CONFLICT(ErrorCategory.CONFLICT, "이미 결제가 끝났거나 취소된 주문입니다."),
    ORDER_ITEM_NOT_REFUNDABLE(ErrorCategory.CONFLICT, "환불할 수 없는 회차가 있습니다. 결제되지 않았거나 이미 환불됐습니다."),
    REFUND_PERIOD_EXPIRED(ErrorCategory.CONFLICT, "결제 후 72시간이 지난 회차가 있어 환불할 수 없습니다.");

    private final ErrorCategory category;
    private final String message;

    OrderErrorCode(ErrorCategory category, String message) {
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
