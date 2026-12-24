package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

// 정산 항목. 정산서에 편입된 배분 한 건
@Entity
@Table(
        name = "monthly_settlement_items",
        uniqueConstraints = @UniqueConstraint(columnNames = "allocation_id")   // 배분 하나는 정산서 하나에만 들어간다
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlySettlementItem {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monthly_settlement_id", nullable = false, updatable = false)
    private MonthlySettlement monthlySettlement;

    @Column(nullable = false, updatable = false)
    private UUID allocationId;              // Allocation.id

    @Column(nullable = false, updatable = false)
    private long creatorAmount;             // 편입 시점 금액
}
