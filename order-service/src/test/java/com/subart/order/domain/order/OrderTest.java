package com.subart.order.domain.order;

import com.subart.order.TestIds;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

// 주문이 항목과 함께 지키는 규칙. I로 시작하는 번호는 spec.md 4장의 불변 조건이다
class OrderTest {

    private static final Instant APPROVED_AT = Instant.parse("2026-12-28T07:05:00Z");

    private final Long memberId = TestIds.next();

    @Test
    @DisplayName("I2. 합계는 항목 가격의 합이고 항목은 주문한 회원의 결제 대기 항목이다")
    void createsWithItems() {
        Order order = Order.create(memberId, List.of(line("700"), line("1000")));

        assertThat(order.getTotalAmount()).isEqualByComparingTo("1700");
        assertThat(order.getItems()).hasSize(2).allSatisfy(item -> {
            assertThat(item.getOrder()).isSameAs(order);
            assertThat(item.getMemberId()).isEqualTo(memberId);
            assertThat(item.getStatus()).isEqualTo(OrderItemStatus.PENDING);
        });
    }

    @Test
    @DisplayName("I1. 회차가 없거나 겹치면 만들지 못한다")
    void rejectsEmptyOrDuplicatedUnits() {
        OrderLine line = line("700");

        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of(line, line)));
    }

    @Test
    @DisplayName("I1. 회차는 50개까지만 담을 수 있다")
    void limitsUnitCount() {
        assertThat(Order.create(memberId, lines(50)).getItems()).hasSize(50);
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, lines(51)));
    }

    @Test
    @DisplayName("가격이나 대여 시간이 0이거나 음수면 만들지 못한다")
    void rejectsNonPositiveValues() {
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of(line("0"))));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of(line("-700"))));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of(line("700", 0))));
        assertThatIllegalArgumentException().isThrownBy(() -> Order.create(memberId, List.of(line("700", -1))));
    }

    @Test
    @DisplayName("결제가 확정되면 모든 항목이 함께 PAID가 되고 끝나는 시각이 채워진다")
    void paysItemsTogether() {
        Order order = Order.create(memberId, List.of(line("700"), line("1000")));

        order.markPaid(APPROVED_AT);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getItems()).allSatisfy(item -> {
            assertThat(item.getStatus()).isEqualTo(OrderItemStatus.PAID);
            assertThat(item.getEndsAt()).isEqualTo(APPROVED_AT.plusSeconds(259_200));
        });
    }

    @Test
    @DisplayName("주문이 실패하면 모든 항목이 함께 CANCELED가 된다")
    void cancelsItemsTogether() {
        Order order = Order.create(memberId, List.of(line("700"), line("1000")));

        order.markFailed();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getItems()).extracting(OrderItem::getStatus).containsOnly(OrderItemStatus.CANCELED);
    }

    @Test
    @DisplayName("회차 구성과 가격이 모두 같아야 같은 주문이다. 순서와 소수점 자릿수는 보지 않는다")
    void comparesUnitsAndPrices() {
        OrderLine first = line("700");
        OrderLine second = line("1000");
        Order order = Order.create(memberId, List.of(first, second));

        assertThat(order.hasSameUnitsAndPrices(List.of(second, first))).isTrue();
        assertThat(order.hasSameUnitsAndPrices(List.of(first, withPrice(second, "1000.00")))).isTrue();
        assertThat(order.hasSameUnitsAndPrices(List.of(first, withPrice(second, "900")))).isFalse();
        assertThat(order.hasSameUnitsAndPrices(List.of(first))).isFalse();
        assertThat(order.hasSameUnitsAndPrices(List.of(first, line("1000")))).isFalse();
    }

    private static OrderLine withPrice(OrderLine line, String price) {
        return new OrderLine(line.unitId(), line.creatorId(), new BigDecimal(price), line.durationSeconds());
    }

    private static List<OrderLine> lines(int count) {
        return Stream.generate(() -> line("700")).limit(count).toList();
    }

    private static OrderLine line(String price) {
        return line(price, 259_200);
    }

    private static OrderLine line(String price, long durationSeconds) {
        return new OrderLine(TestIds.next(), TestIds.next(), new BigDecimal(price), durationSeconds);
    }
}
