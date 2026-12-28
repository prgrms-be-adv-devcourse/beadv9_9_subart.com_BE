package com.subart.settlement.domain;

import com.subart.common.id.UuidV7;
import com.subart.common.money.Amounts;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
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
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monthly_settlement_id", nullable = false, updatable = false)
    private MonthlySettlement monthlySettlement;

    @Column(nullable = false, updatable = false)
    private UUID allocationId;              // Allocation.id

    @Column(nullable = false, updatable = false, precision = Amounts.PRECISION, scale = Amounts.SCALE)
    private BigDecimal creatorAmount;       // 편입 시점 금액

    // 정산서(MonthlySettlement.addItem)를 거쳐서만 만든다
    static MonthlySettlementItem of(MonthlySettlement monthlySettlement, UUID allocationId, BigDecimal creatorAmount) {
        MonthlySettlementItem item = new MonthlySettlementItem();
        item.id = UuidV7.generate();
        item.monthlySettlement = monthlySettlement;
        item.allocationId = allocationId;
        item.creatorAmount = creatorAmount;
        return item;
    }
}
