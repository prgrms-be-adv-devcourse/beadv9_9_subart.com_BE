package com.subart.order.infrastructure;

import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.RefundResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

// 임시 구현. 결제를 저장하지 않고, 모든 결제가 아직 시작되지 않았다(READY)고 답한다.
// 결제 패키지에 PaymentFacade의 구현이 생기면 이 클래스를 지운다.
@Component
class TemporaryPaymentFacade implements PaymentFacade {

    @Override
    public void prepare(UUID orderId, UUID memberId, BigDecimal amount) {
    }

    @Override
    public boolean failIfReady(UUID orderId) {
        return true;
    }

    @Override
    public RefundResult requestRefund(UUID orderId, UUID orderItemId, UUID rentalEntitlementId, UUID memberId, BigDecimal amount) {
        throw new UnsupportedOperationException("환불은 결제 패키지의 구현이 필요하다");
    }
}
