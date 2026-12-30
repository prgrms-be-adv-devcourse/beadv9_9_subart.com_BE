package com.subart.order.infrastructure;

import com.subart.payment.application.PaymentFacade;
import com.subart.payment.application.RefundResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

// 임시 구현. 결제를 저장하지 않고, 모든 결제가 아직 시작되지 않았다(READY)고 답한다.
// 결제 패키지에 PaymentFacade의 구현이 생기면 이 클래스를 지운다.
@Component
class DefaultPaymentFacade implements PaymentFacade {

    @Override
    public void prepare(Long orderId, Long memberId, BigDecimal amount) {
    }

    @Override
    public boolean failIfReady(Long orderId) {
        return true;
    }

    @Override
    public RefundResult requestRefund(Long orderId, Long orderItemId, Long rentalEntitlementId, Long memberId, BigDecimal amount) {
        throw new UnsupportedOperationException("환불은 결제 패키지의 구현이 필요하다");
    }
}
