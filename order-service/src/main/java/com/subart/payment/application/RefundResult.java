package com.subart.payment.application;

import com.subart.payment.domain.refund.RefundStatus;

public record RefundResult(Long refundId, RefundStatus status) {
}
