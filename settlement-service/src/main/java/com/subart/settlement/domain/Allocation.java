package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

// 배분. 주문 항목 한 건의 매출을 창작자 몫과 플랫폼 몫으로 나눈 기록
@Entity
@Table(
        name = "allocation",
        uniqueConstraints = @UniqueConstraint(columnNames = {"order_item_id", "creator_id"}),
        indexes = @Index(columnList = "status, recognized_at")   // 월 정산 배치: 기간 내 CALCULATED 배분 조회
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Allocation extends AssignedIdEntity<UUID> {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @Column(nullable = false, updatable = false)
    private Long orderItemId;               // 매출 원천. order-service order_items.id

    @Column(nullable = false, updatable = false)
    private Long creatorId;                 // 배분 대상. user-service creators.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RevenueSourceType revenueSourceType;

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal basisAmount;         // 배분 기준액

    @Column(nullable = false, updatable = false)
    private int creatorRateBps;             // 창작자 비율. 8000 = 80%

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal creatorAmount;       // 창작자 몫. 원 단위

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal platformAmount;      // 플랫폼 몫

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AllocationStatus status;

    @Column(nullable = false, updatable = false)
    private Instant recognizedAt;           // 매출 인식 시각(결제 승인 시각). 월 정산 기간을 이 값으로 판단한다

    @Column(nullable = false, updatable = false)
    private Instant calculatedAt;           // 배분 계산 시각

    @Version
    @Column(nullable = false)
    private long version;                   // 낙관적 잠금

    private static final BigDecimal BPS_DENOMINATOR = BigDecimal.valueOf(10_000);   // 10000bps = 100%

    // 배분 계산. 비율은 매출 유형이 정한다. 창작자 몫은 원 단위로 반올림하고, 플랫폼 몫은 기준액에서 창작자 몫을 뺀 나머지다
    public static Allocation calculate(Long orderItemId, Long creatorId, RevenueSourceType revenueSourceType,
                                       BigDecimal basisAmount, Instant recognizedAt, Instant now) {
        Objects.requireNonNull(orderItemId, "orderItemId");
        Objects.requireNonNull(creatorId, "creatorId");
        Objects.requireNonNull(revenueSourceType, "revenueSourceType");
        Objects.requireNonNull(basisAmount, "basisAmount");
        Objects.requireNonNull(recognizedAt, "recognizedAt");
        Objects.requireNonNull(now, "now");
        if (basisAmount.signum() <= 0) {
            throw new IllegalArgumentException("기준액은 0보다 커야 한다: " + basisAmount);
        }

        Allocation allocation = new Allocation();
        allocation.id = UuidV7.generate();
        allocation.orderItemId = orderItemId;
        allocation.creatorId = creatorId;
        allocation.revenueSourceType = revenueSourceType;
        allocation.basisAmount = Amounts.normalize(basisAmount, "기준액");
        allocation.creatorRateBps = revenueSourceType.getCreatorRateBps();
        allocation.creatorAmount = roundHalfUp(allocation.basisAmount, allocation.creatorRateBps);
        allocation.platformAmount = allocation.basisAmount.subtract(allocation.creatorAmount);
        allocation.status = AllocationStatus.CALCULATED;
        allocation.recognizedAt = recognizedAt;
        allocation.calculatedAt = now;
        return allocation;
    }

    // 지급 보류. 아직 지급되지 않은 배분(CALCULATED, BATCHED)만 보류할 수 있다
    public void hold() {
        if (status != AllocationStatus.CALCULATED && status != AllocationStatus.BATCHED) {
            throw new IllegalStateException("보류할 수 없는 상태: " + status);
        }
        status = AllocationStatus.HELD;
    }

    // 보류 해제(환불 실패). 정산서에 들어간 적 없는 배분에 쓴다. 다시 월 정산 편입 대상이 된다
    public void release() {
        if (status != AllocationStatus.HELD) {
            throw new IllegalStateException("보류를 해제할 수 없는 상태: " + status);
        }
        status = AllocationStatus.CALCULATED;
    }

    // 보류 해제(환불 실패). 정산서에 든 채로 보류했던 배분에 쓴다. 그 정산서의 편입 상태로 돌아간다
    public void releaseToBatched() {
        if (status != AllocationStatus.HELD) {
            throw new IllegalStateException("보류를 해제할 수 없는 상태: " + status);
        }
        status = AllocationStatus.BATCHED;
    }

    // 월 정산서 편입
    public void batch() {
        if (status != AllocationStatus.CALCULATED) {
            throw new IllegalStateException("정산서에 편입할 수 없는 상태: " + status);
        }
        status = AllocationStatus.BATCHED;
    }

    // 지급 완료
    public void settle() {
        if (status != AllocationStatus.BATCHED) {
            throw new IllegalStateException("지급 완료로 바꿀 수 없는 상태: " + status);
        }
        status = AllocationStatus.SETTLED;
    }

    // 환불 성공으로 무효. 지급 전 보류(HELD) 상태에서만 가능하다.
    // 지급이 끝난 배분(SETTLED)은 무효로 바꾸지 않는다. 환불은 결제 후 72시간 안이고 지급은 다음 달 15일이라
    // 정상 흐름에서는 지급된 배분에 환불이 오지 않는다. 그런 환불 요청은 유스케이스가 거절한다
    public void markVoid() {
        if (status != AllocationStatus.HELD) {
            throw new IllegalStateException("무효로 바꿀 수 없는 상태: " + status);
        }
        status = AllocationStatus.VOID;
    }

    // 기준액 × 비율(bps)을 원 단위로 반올림한다. 0.5원은 올린다
    private static BigDecimal roundHalfUp(BigDecimal basisAmount, int rateBps) {
        return basisAmount.multiply(BigDecimal.valueOf(rateBps))
                .divide(BPS_DENOMINATOR, 0, RoundingMode.HALF_UP)
                .setScale(Amounts.SCALE);
    }
}
