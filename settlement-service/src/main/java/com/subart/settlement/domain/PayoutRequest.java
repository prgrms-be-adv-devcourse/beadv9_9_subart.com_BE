package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

// 지급 요청. 지급사에 보내는 이체 요청 한 건
@Entity
@Table(
        name = "payout_requests",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "adjustment_id"),
                @UniqueConstraint(columnNames = "obligation_key"),
                @UniqueConstraint(columnNames = "provider_request_key"),
                @UniqueConstraint(columnNames = "provider_transfer_id")
        },
        indexes = @Index(columnList = "status")   // 지급 재처리: FAILED, UNKNOWN 지급 요청 조회
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PayoutRequest extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private UUID monthlySettlementId;       // MonthlySettlement.id

    @Column(updatable = false)
    private UUID adjustmentId;              // 양수 조정 지급일 때만. Adjustment.id

    @Column(nullable = false, updatable = false)
    private String obligationKey;           // 지급 의무 키. 예: SETTLEMENT:{정산서 id}

    @Column(nullable = false)
    private String providerRequestKey;      // 지급사 멱등 키

    @Column
    private String providerTransferId;      // 지급사 이체 ID. 이체가 성공하면 받는다

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal requestedAmount;     // 요청 금액

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PayoutRequestStatus status;

    @Column(nullable = false)
    private Instant requestedAt;            // 요청 시각

    @Version
    @Column(nullable = false)
    private long version;                   // 낙관적 잠금

    // 정산서 한 건의 지급 요청을 만든다. 지급 의무 키가 유니크라 한 정산서에 지급 요청은 하나만 생긴다
    public static PayoutRequest forSettlement(UUID monthlySettlementId, BigDecimal requestedAmount, Instant now) {
        Objects.requireNonNull(monthlySettlementId, "monthlySettlementId");
        Objects.requireNonNull(requestedAmount, "requestedAmount");
        Objects.requireNonNull(now, "now");
        if (requestedAmount.signum() <= 0) {
            throw new IllegalArgumentException("요청 금액은 0보다 커야 한다: " + requestedAmount);
        }

        PayoutRequest request = new PayoutRequest();
        request.id = UuidV7.generate();
        request.monthlySettlementId = monthlySettlementId;
        request.obligationKey = "SETTLEMENT:" + monthlySettlementId;
        request.providerRequestKey = newProviderRequestKey();
        request.requestedAmount = Amounts.normalize(requestedAmount, "요청 금액");
        request.status = PayoutRequestStatus.REQUESTED;
        request.requestedAt = now;
        return request;
    }

    // 지급사로 보냈다
    public void startProcessing() {
        if (status != PayoutRequestStatus.REQUESTED) {
            throw new IllegalStateException("전송 처리할 수 없는 상태: " + status);
        }
        status = PayoutRequestStatus.PROCESSING;
    }

    // 이체 성공. 응답으로 바로 알았거나(PROCESSING), 결과를 조회해서 알았다(UNKNOWN)
    public void succeed(String providerTransferId) {
        requireInFlight("성공 처리할 수 없는 상태");
        if (providerTransferId == null || providerTransferId.isBlank()) {
            throw new IllegalArgumentException("지급사 이체 ID가 비어 있다");
        }
        this.providerTransferId = providerTransferId;
        status = PayoutRequestStatus.SUCCEEDED;
    }

    // 이체 실패. 응답으로 바로 알았거나(PROCESSING), 결과를 조회해서 알았다(UNKNOWN)
    public void fail() {
        requireInFlight("실패 처리할 수 없는 상태");
        status = PayoutRequestStatus.FAILED;
    }

    // 응답이 없어 결과를 모른다. 다시 보내지 않고 지급사에 결과를 조회한다
    public void markUnknown() {
        if (status != PayoutRequestStatus.PROCESSING) {
            throw new IllegalStateException("결과 모름으로 바꿀 수 없는 상태: " + status);
        }
        status = PayoutRequestStatus.UNKNOWN;
    }

    // 재처리. 실패한 지급 요청만 다시 보낼 수 있다.
    // 지급사는 같은 멱등 키에 같은 결과를 돌려주므로 멱등 키를 새로 만든다.
    // UNKNOWN은 이체가 됐을 수도 있어서 다시 보내지 않는다. 같은 멱등 키로 결과를 먼저 조회한다
    public void retry(Instant now) {
        Objects.requireNonNull(now, "now");
        if (status == PayoutRequestStatus.UNKNOWN) {
            throw new IllegalStateException("결과를 모르는 지급 요청은 다시 보낼 수 없다. 결과를 먼저 조회한다");
        }
        if (status != PayoutRequestStatus.FAILED) {
            throw new IllegalStateException("재처리할 수 없는 상태: " + status);
        }
        providerRequestKey = newProviderRequestKey();
        requestedAt = now;
        status = PayoutRequestStatus.REQUESTED;
    }

    private void requireInFlight(String message) {
        if (status != PayoutRequestStatus.PROCESSING && status != PayoutRequestStatus.UNKNOWN) {
            throw new IllegalStateException(message + ": " + status);
        }
    }

    private static String newProviderRequestKey() {
        return UuidV7.generate().toString();
    }
}
