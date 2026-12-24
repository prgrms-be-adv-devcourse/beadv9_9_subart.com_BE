package com.subart.settlement.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// 월 정산서. 창작자 한 명의 한 달 치 배분을 모은 것
@Entity
@Table(
        name = "monthly_settlements",
        uniqueConstraints = @UniqueConstraint(columnNames = {"creator_id", "period_start_date"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlySettlement {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID creatorId;                 // 정산 대상. user-service creators.id

    @Column(nullable = false, updatable = false)
    private LocalDate periodStartDate;      // 정산 기간 시작일 (포함)

    @Column(nullable = false, updatable = false)
    private LocalDate periodEndDateExclusive;   // 정산 기간 종료일 (미포함)

    @Column(nullable = false)
    private LocalDate scheduledPayoutDate;  // 지급 예정일. 당월 15일

    @Column(nullable = false)
    private long totalAmount;               // 정산 항목 창작자 몫 합계

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MonthlySettlementStatus status;

    @Version
    @Column(nullable = false)
    private long version;                   // 낙관적 잠금

    // 정산 항목. DRAFT일 때만 넣고 뺄 수 있다
    @OneToMany(mappedBy = "monthlySettlement", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MonthlySettlementItem> items = new ArrayList<>();
}
