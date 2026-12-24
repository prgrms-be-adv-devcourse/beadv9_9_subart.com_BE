package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

// 배분. 주문 항목 한 건의 매출을 창작자 몫과 플랫폼 몫으로 나눈 기록
@Entity
@Table(
        name = "allocations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"order_item_id", "creator_id"}),
        indexes = @Index(columnList = "status, recognized_at")   // 월 정산 배치: 기간 내 CALCULATED 배분 조회
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Allocation {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID orderItemId;               // 매출 원천. order-service order_items.id

    @Column(nullable = false, updatable = false)
    private UUID creatorId;                 // 배분 대상. user-service creators.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RevenueSourceType revenueSourceType;

    @Column(nullable = false, updatable = false)
    private long basisAmount;               // 배분 기준액

    @Column(nullable = false, updatable = false)
    private int creatorRateBps;             // 창작자 비율. 8000 = 80%

    @Column(nullable = false, updatable = false)
    private long creatorAmount;             // 창작자 몫

    @Column(nullable = false, updatable = false)
    private long platformAmount;            // 플랫폼 몫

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
}
