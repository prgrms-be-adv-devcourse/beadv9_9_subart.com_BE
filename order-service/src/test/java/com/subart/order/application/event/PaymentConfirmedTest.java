package com.subart.order.application.event;

import com.subart.order.application.event.PaymentConfirmed.Item;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentConfirmedTest {

    private static final Instant APPROVED_AT = Instant.parse("2026-12-30T01:00:00Z");

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    // 정산과 맞춘 형식이다. 이 테스트가 깨지면 정산이 이벤트를 읽지 못할 수 있으므로, 기대값을 고치기 전에 정산과 맞춘다
    @Test
    @DisplayName("정산과 맞춘 JSON으로 나간다. 필드 이름, 숫자 식별자, 소수 둘째 자리 금액, UTC 시각")
    void serializesToAgreedJson() {
        PaymentConfirmed event = new PaymentConfirmed(501L, APPROVED_AT, List.of(
                new Item(901L, 77L, new BigDecimal("500")),
                new Item(902L, 78L, new BigDecimal("1000.00"))));

        String expected = """
                {
                  "paymentId": 501,
                  "approvedAt": "2026-12-30T01:00:00Z",
                  "items": [
                    { "orderItemId": 901, "creatorId": 77, "price": 500.00 },
                    { "orderItemId": 902, "creatorId": 78, "price": 1000.00 }
                  ]
                }
                """;

        // 값에는 공백이 없어서 공백만 지우면 글자까지 비교할 수 있다. 500과 500.00의 차이도 잡는다
        assertEquals(expected.replaceAll("\\s", ""), jsonMapper.writeValueAsString(event));
    }

    @Test
    @DisplayName("회차가 없으면 만들 수 없다")
    void rejectsEmptyItems() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentConfirmed(501L, APPROVED_AT, List.of()));
    }

    @Test
    @DisplayName("같은 주문 항목이 두 번 들어 있으면 만들 수 없다")
    void rejectsDuplicateOrderItem() {
        List<Item> items = List.of(item("500"), item("500"));

        assertThrows(IllegalArgumentException.class, () -> new PaymentConfirmed(501L, APPROVED_AT, items));
    }

    @Test
    @DisplayName("가격이 0 이하거나 소수 셋째 자리까지 있으면 만들 수 없다")
    void rejectsInvalidPrice() {
        assertThrows(IllegalArgumentException.class, () -> item("0"));
        assertThrows(IllegalArgumentException.class, () -> item("-1"));
        assertThrows(IllegalArgumentException.class, () -> item("500.001"));
    }

    @Test
    @DisplayName("필수 값이 없으면 만들 수 없다")
    void rejectsMissingValues() {
        List<Item> items = List.of(item("500"));

        assertThrows(IllegalArgumentException.class, () -> new PaymentConfirmed(null, APPROVED_AT, items));
        assertThrows(IllegalArgumentException.class, () -> new PaymentConfirmed(501L, null, items));
        assertThrows(IllegalArgumentException.class, () -> new PaymentConfirmed(501L, APPROVED_AT, null));
        assertThrows(IllegalArgumentException.class, () -> new Item(null, 77L, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> new Item(901L, null, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> new Item(901L, 77L, null));
    }

    @Test
    @DisplayName("만든 뒤에 원래 목록을 바꿔도 이벤트는 바뀌지 않는다")
    void copiesItems() {
        List<Item> items = new ArrayList<>(List.of(item("500")));
        PaymentConfirmed event = new PaymentConfirmed(501L, APPROVED_AT, items);

        items.clear();

        assertEquals(1, event.items().size());
    }

    private static Item item(String price) {
        return new Item(901L, 77L, new BigDecimal(price));
    }
}
