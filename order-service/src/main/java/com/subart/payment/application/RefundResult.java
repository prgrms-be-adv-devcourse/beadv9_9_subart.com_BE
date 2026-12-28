package com.subart.payment.application;

import com.subart.payment.domain.refund.RefundStatus;

import java.util.UUID;

public record RefundResult(UUID refundId, RefundStatus status) {
}
