package com.subart.order.domain.order;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// spec.md 3장의 상태 전이. 표에 없는 전이는 거절한다
class OrderStatusTransitionTest {

    private static final Instant APPROVED_AT = Instant.parse("2026-12-28T07:05:00Z");
    private static final Instant ENDS_AT = Instant.parse("2026-12-31T07:05:00Z");

    @Test
    @DisplayName("결제 대기 주문은 결제 확정이나 실패로 바뀐다")
    void changesPendingOrder() {
        Order paid = order(OrderStatus.PENDING);
        Order failed = order(OrderStatus.PENDING);

        paid.markPaid(APPROVED_AT);
        failed.markFailed();

        assertThat(paid.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(failed.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "PENDING")
    @DisplayName("결제 대기가 아닌 주문의 상태는 바꾸지 못한다")
    void rejectsFinishedOrder(OrderStatus status) {
        Order order = order(status);

        assertThatThrownBy(() -> order.markPaid(APPROVED_AT)).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.ORDER_STATUS_CONFLICT));
        assertThatThrownBy(order::markFailed).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(OrderErrorCode.ORDER_STATUS_CONFLICT));
        assertThat(order.getStatus()).isEqualTo(status);
    }

    @Test
    @DisplayName("항목의 결제가 확정되면 승인 시각에 대여 시간을 더해 끝나는 시각을 채운다")
    void fillsEndsAtWhenItemPaid() {
        OrderItem item = item(OrderItemStatus.PENDING, null);

        item.markPaid(APPROVED_AT);

        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.PAID);
        assertThat(item.getEndsAt()).isEqualTo(ENDS_AT);
    }

    @Test
    @DisplayName("결제되지 않고 끝난 항목에는 끝나는 시각이 없다")
    void cancelsPendingItem() {
        OrderItem item = item(OrderItemStatus.PENDING, null);

        item.cancel();

        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.CANCELED);
        assertThat(item.getEndsAt()).isNull();
    }

    @Test
    @DisplayName("항목을 환불해도 끝나는 시각은 바뀌지 않는다")
    void keepsEndsAtWhenItemRefunded() {
        OrderItem item = item(OrderItemStatus.PAID, ENDS_AT);

        item.markRefunded();

        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.REFUNDED);
        assertThat(item.getEndsAt()).isEqualTo(ENDS_AT);
    }

    @ParameterizedTest
    @EnumSource(value = OrderItemStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "PENDING")
    @DisplayName("결제 대기가 아닌 항목은 결제 확정이나 취소로 바꾸지 못한다")
    void rejectsPaidOrCancelUnlessPending(OrderItemStatus status) {
        OrderItem item = item(status, null);

        assertThatIllegalStateException().isThrownBy(() -> item.markPaid(APPROVED_AT));
        assertThatIllegalStateException().isThrownBy(item::cancel);
        assertThat(item.getStatus()).isEqualTo(status);
        assertThat(item.getEndsAt()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = OrderItemStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "PAID")
    @DisplayName("결제가 확정된 항목만 환불된다")
    void rejectsRefundUnlessPaid(OrderItemStatus status) {
        OrderItem item = item(status, null);

        assertThatIllegalStateException().isThrownBy(item::markRefunded);
        assertThat(item.getStatus()).isEqualTo(status);
    }

    // 여러 상태에서 시작해야 해서 필드를 직접 채운다
    private static Order order(OrderStatus status) {
        Order order = BeanUtils.instantiateClass(Order.class);
        ReflectionTestUtils.setField(order, "status", status);
        return order;
    }

    private static OrderItem item(OrderItemStatus status, Instant endsAt) {
        OrderItem item = BeanUtils.instantiateClass(OrderItem.class);
        ReflectionTestUtils.setField(item, "durationSeconds", Duration.ofHours(72).toSeconds());
        ReflectionTestUtils.setField(item, "status", status);
        ReflectionTestUtils.setField(item, "endsAt", endsAt);
        return item;
    }
}
