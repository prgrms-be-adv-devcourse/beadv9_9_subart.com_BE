package com.subart.settlement.application.event;

import com.subart.settlement.application.CreateAllocationCommand;
import com.subart.settlement.domain.RevenueSourceType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentConfirmedTest {

    // 주문의 PaymentConfirmedTest와 같은 JSON이다(#161). 한쪽만 바꾸면 안 된다
    private static final String AGREED_JSON = """
            {
              "paymentId": 501,
              "approvedAt": "2026-12-30T01:00:00Z",
              "items": [
                { "orderItemId": 901, "creatorId": 77, "price": 500.00 },
                { "orderItemId": 902, "creatorId": 78, "price": 1000.00 }
              ]
            }
            """;

    private static final Instant APPROVED_AT = Instant.parse("2026-12-30T01:00:00Z");

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    @DisplayName("주문과 맞춘 JSON을 읽는다. 필드 이름, 숫자 식별자, 소수 둘째 자리 금액, UTC 시각")
    void readsAgreedJson() {
        PaymentConfirmed event = jsonMapper.readValue(AGREED_JSON, PaymentConfirmed.class);

        assertThat(event.paymentId()).isEqualTo(501L);
        assertThat(event.approvedAt()).isEqualTo(APPROVED_AT);
        assertThat(event.items()).hasSize(2);
        PaymentConfirmed.Item first = event.items().getFirst();
        assertThat(first.orderItemId()).isEqualTo(901L);
        assertThat(first.creatorId()).isEqualTo(77L);
        assertThat(first.price()).isEqualByComparingTo("500");
        PaymentConfirmed.Item second = event.items().getLast();
        assertThat(second.orderItemId()).isEqualTo(902L);
        assertThat(second.creatorId()).isEqualTo(78L);
        assertThat(second.price()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("회차마다 배분 요청 하나로 바꾼다. 가격은 기준액, 승인 시각은 매출 인식 시각, 매출 유형은 RENTAL_SALE")
    void convertsToCommands() {
        PaymentConfirmed event = jsonMapper.readValue(AGREED_JSON, PaymentConfirmed.class);

        List<CreateAllocationCommand> commands = event.toCommands();

        assertThat(commands).hasSize(2);
        CreateAllocationCommand first = commands.getFirst();
        assertThat(first.orderItemId()).isEqualTo(901L);
        assertThat(first.creatorId()).isEqualTo(77L);
        assertThat(first.revenueSourceType()).isEqualTo(RevenueSourceType.RENTAL_SALE);
        assertThat(first.basisAmount()).isEqualByComparingTo("500");
        assertThat(first.recognizedAt()).isEqualTo(APPROVED_AT);
        // 회차가 달라도 승인 시각과 매출 유형은 같다
        CreateAllocationCommand second = commands.getLast();
        assertThat(second.orderItemId()).isEqualTo(902L);
        assertThat(second.creatorId()).isEqualTo(78L);
        assertThat(second.revenueSourceType()).isEqualTo(RevenueSourceType.RENTAL_SALE);
        assertThat(second.basisAmount()).isEqualByComparingTo("1000");
        assertThat(second.recognizedAt()).isEqualTo(APPROVED_AT);
    }

    @Test
    @DisplayName("모르는 항목이 더 있어도 읽는다. 이벤트 식별자와 발생 시각이 나중에 더해진다")
    void ignoresUnknownFields() {
        String json = """
                {
                  "eventId": "0196f3a2-0000-7000-8000-000000000001",
                  "occurredAt": "2026-12-30T01:00:01Z",
                  "paymentId": 501,
                  "approvedAt": "2026-12-30T01:00:00Z",
                  "items": [
                    { "orderItemId": 901, "creatorId": 77, "price": 500.00, "unitId": 3 }
                  ]
                }
                """;

        PaymentConfirmed event = jsonMapper.readValue(json, PaymentConfirmed.class);

        assertThat(event.paymentId()).isEqualTo(501L);
        assertThat(event.approvedAt()).isEqualTo(APPROVED_AT);
        assertThat(event.items()).hasSize(1);
        assertThat(event.items().getFirst().orderItemId()).isEqualTo(901L);
    }
}
