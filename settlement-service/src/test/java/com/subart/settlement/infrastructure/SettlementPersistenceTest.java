package com.subart.settlement.infrastructure;

import com.subart.settlement.TestIds;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.PayoutRequest;
import com.subart.settlement.domain.RevenueSourceType;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 실제 PostgreSQL에 저장하면서 엔터티와 테이블 제약이 기대대로 동작하는지 본다.
//
// - Docker가 떠 있어야 한다. 테스트가 PostgreSQL 17 컨테이너를 띄우고 끝나면 지운다.
// - 컨테이너는 클래스 전체에서 한 번만 뜬다. 앞 테스트가 넣은 행이 남으므로 식별자와 키는 매번 새로 만든다.
// - 제약 위반을 그 줄에서 보려면 save가 아니라 saveAndFlush를 쓴다.
// - 테스트 메서드에 @Transactional을 붙이지 않는다. 붙이면 다시 읽을 때 DB가 아니라
//   메모리에 있던 같은 객체가 나와서, 실제로 저장됐는지 확인할 수 없다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.properties.hibernate.generate_statistics=true"   // SQL 실행 횟수를 세는 데 쓴다
})
class SettlementPersistenceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private static final Instant NOW = Instant.parse("2026-12-15T01:00:00Z");

    @Autowired
    TestAllocationRepository allocationRepository;

    @Autowired
    TestMonthlySettlementRepository settlementRepository;

    @Autowired
    TestPayoutRequestRepository payoutRequestRepository;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Nested
    @DisplayName("식별자를 직접 넣은 엔터티 저장")
    class AssignedId {

        @Test
        @DisplayName("새 배분을 저장하면 SELECT 없이 INSERT 한 번만 나간다")
        void savesAllocationWithInsertOnly() {
            Allocation allocation = newAllocation();
            statistics().clear();

            allocationRepository.saveAndFlush(allocation);

            // merge로 갔다면 SELECT가 먼저 나가서 2가 된다
            assertThat(statistics().getPrepareStatementCount()).isEqualTo(1);
            assertThat(statistics().getEntityInsertCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("저장한 배분을 다시 읽으면 넣은 값이 그대로 나온다")
        void readsSavedAllocation() {
            Long orderItemId = TestIds.random();
            Long creatorId = TestIds.random();
            Allocation allocation = allocationRepository.saveAndFlush(newAllocation(orderItemId, creatorId));

            Allocation found = allocationRepository.findById(allocation.getId()).orElseThrow();

            assertThat(found).isNotSameAs(allocation);   // DB에서 새로 읽은 객체다
            assertThat(found.getOrderItemId()).isEqualTo(orderItemId);
            assertThat(found.getCreatorId()).isEqualTo(creatorId);
            assertThat(found.getRevenueSourceType()).isEqualTo(RevenueSourceType.RENTAL_SALE);
            assertThat(found.getBasisAmount()).isEqualByComparingTo("1000");
            assertThat(found.getCreatorRateBps()).isEqualTo(8000);
            assertThat(found.getCreatorAmount()).isEqualByComparingTo("800");
            assertThat(found.getPlatformAmount()).isEqualByComparingTo("200");
            assertThat(found.getStatus()).isEqualTo(AllocationStatus.CALCULATED);
            assertThat(found.getRecognizedAt()).isEqualTo(NOW);
            assertThat(found.getCalculatedAt()).isEqualTo(NOW);
            assertThat(found.isNew()).isFalse();
        }

        @Test
        @DisplayName("정산서를 저장하면 항목도 함께 저장된다")
        void savesSettlementWithItems() {
            Long creatorId = TestIds.random();
            // 정산 항목이 배분을 FK로 가리키므로 배분을 먼저 저장한다
            Allocation first = allocationRepository.saveAndFlush(newAllocation(TestIds.random(), creatorId));
            Allocation second = allocationRepository.saveAndFlush(newAllocation(TestIds.random(), creatorId));
            MonthlySettlement settlement = newSettlement(creatorId);
            settlement.addItem(first);
            settlement.addItem(second);

            settlementRepository.saveAndFlush(settlement);

            // 항목은 지연 로딩이라 트랜잭션 안에서 읽는다
            transactionTemplate.executeWithoutResult(status -> {
                MonthlySettlement found = settlementRepository.findById(settlement.getId()).orElseThrow();
                assertThat(found).isNotSameAs(settlement);
                assertThat(found.getTotalAmount()).isEqualByComparingTo("1600");
                assertThat(found.getItems())
                        .extracting(item -> item.getAllocationId())
                        .containsExactlyInAnyOrder(first.getId(), second.getId());
                assertThat(found.getItems())
                        .allSatisfy(item -> assertThat(item.getCreatorAmount()).isEqualByComparingTo("800"));
            });
        }
    }

    @Nested
    @DisplayName("유니크 제약")
    class UniqueConstraints {

        @Test
        @DisplayName("같은 주문 항목·창작자로 배분을 두 번 저장할 수 없다")
        void rejectsDuplicateAllocation() {
            Long orderItemId = TestIds.random();
            Long creatorId = TestIds.random();
            allocationRepository.saveAndFlush(newAllocation(orderItemId, creatorId));

            assertThatThrownBy(() -> allocationRepository.saveAndFlush(newAllocation(orderItemId, creatorId)))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("uq_allocation_order_item_id_creator_id");
        }

        @Test
        @DisplayName("같은 창작자·같은 달의 정산서를 두 번 저장할 수 없다")
        void rejectsDuplicateSettlement() {
            Long creatorId = TestIds.random();
            settlementRepository.saveAndFlush(newSettlement(creatorId));

            assertThatThrownBy(() -> settlementRepository.saveAndFlush(newSettlement(creatorId)))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("uq_monthly_settlement_creator_period_start");
        }

        @Test
        @DisplayName("한 정산서에 지급 요청을 두 번 저장할 수 없다")
        void rejectsDuplicatePayoutRequest() {
            // 지급 요청이 정산서를 FK로 가리키므로 정산서를 먼저 저장한다
            MonthlySettlement settlement = settlementRepository.saveAndFlush(newSettlement(TestIds.random()));
            payoutRequestRepository.saveAndFlush(newPayoutRequest(settlement.getId()));

            // 식별자와 지급사 멱등 키는 새로 만들어지지만 지급 의무 키가 같다
            assertThatThrownBy(() -> payoutRequestRepository.saveAndFlush(newPayoutRequest(settlement.getId())))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("uq_payout_request_obligation_key");
        }
    }

    @Nested
    @DisplayName("낙관적 잠금")
    class OptimisticLock {

        @Test
        @DisplayName("배분을 수정하면 버전이 1 올라간다")
        void incrementsVersion() {
            Allocation saved = allocationRepository.saveAndFlush(newAllocation());
            long versionBefore = saved.getVersion();

            saved.hold();
            Allocation updated = allocationRepository.saveAndFlush(saved);

            assertThat(updated.getVersion()).isEqualTo(versionBefore + 1);
            Allocation found = allocationRepository.findById(saved.getId()).orElseThrow();
            assertThat(found.getVersion()).isEqualTo(versionBefore + 1);
            assertThat(found.getStatus()).isEqualTo(AllocationStatus.HELD);
        }

        @Test
        @DisplayName("옛 버전의 배분으로 수정하면 거부된다")
        void rejectsStaleUpdate() {
            UUID id = allocationRepository.saveAndFlush(newAllocation()).getId();
            // 트랜잭션 밖에서 읽으므로 같은 행을 가리키는 서로 다른 객체 두 개가 된다
            Allocation first = allocationRepository.findById(id).orElseThrow();
            Allocation second = allocationRepository.findById(id).orElseThrow();
            assertThat(first).isNotSameAs(second);

            first.hold();
            allocationRepository.saveAndFlush(first);

            // second는 first가 올리기 전의 버전을 들고 있다
            second.hold();
            assertThatThrownBy(() -> allocationRepository.saveAndFlush(second))
                    .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        }
    }

    @Nested
    @DisplayName("외래 키")
    class ForeignKeys {

        @Test
        @DisplayName("없는 정산서를 가리키는 지급 요청은 저장할 수 없다")
        void rejectsPayoutRequestWithoutSettlement() {
            UUID missingSettlementId = UUID.randomUUID();

            assertThatThrownBy(() -> payoutRequestRepository.saveAndFlush(newPayoutRequest(missingSettlementId)))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasMessageContaining("fk_payout_request_monthly_settlement");
        }
    }

    // SQL 실행 횟수를 세는 통계. clear()로 0으로 만들고 getPrepareStatementCount()로 읽는다
    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }

    // 주문 항목과 창작자가 매번 다른 새 배분
    private static Allocation newAllocation() {
        return newAllocation(TestIds.random(), TestIds.random());
    }

    // 기준액 1000원. 창작자 몫 800원, 플랫폼 몫 200원
    private static Allocation newAllocation(Long orderItemId, Long creatorId) {
        return Allocation.calculate(orderItemId, creatorId, RevenueSourceType.RENTAL_SALE,
                new BigDecimal("1000"), NOW, NOW);
    }

    // 2026년 11월 치 빈 정산서 (DRAFT)
    private static MonthlySettlement newSettlement(Long creatorId) {
        return MonthlySettlement.create(creatorId,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
    }

    private static PayoutRequest newPayoutRequest(UUID monthlySettlementId) {
        return PayoutRequest.forSettlement(monthlySettlementId, new BigDecimal("800"), NOW);
    }
}
