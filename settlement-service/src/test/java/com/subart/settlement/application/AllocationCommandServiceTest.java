package com.subart.settlement.application;

import com.subart.settlement.TestIds;
import com.subart.common.error.BusinessException;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.AllocationStatus;
import com.subart.settlement.domain.RevenueSourceType;
import com.subart.settlement.domain.SettlementErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 배분 생성 유스케이스의 규칙을 본다. DB와 Docker가 필요 없다.
// 저장소는 메모리에 담는 가짜(FakeAllocationRepository)를 쓴다
class AllocationCommandServiceTest {

    private static final Instant RECOGNIZED_AT = Instant.parse("2026-12-15T01:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-15T01:00:05Z");
    private static final Long ORDER_ITEM = TestIds.random();
    private static final Long CREATOR = TestIds.random();

    private final FakeAllocationRepository allocationRepository = new FakeAllocationRepository();
    private final AllocationCommandService service =
        new AllocationCommandService(allocationRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("처음 온 요청이면 배분을 계산해 저장하고 created가 true다")
    void createsAllocation() {
        AllocationCreation result = service.create(command("1000"));

        assertThat(result.created()).isTrue();
        AllocationInfo info = result.allocation();
        assertThat(info.orderItemId()).isEqualTo(ORDER_ITEM);
        assertThat(info.creatorId()).isEqualTo(CREATOR);
        assertThat(info.basisAmount()).isEqualByComparingTo("1000");
        assertThat(info.creatorRateBps()).isEqualTo(8000);
        assertThat(info.creatorAmount()).isEqualByComparingTo("800");
        assertThat(info.platformAmount()).isEqualByComparingTo("200");
        assertThat(info.status()).isEqualTo(AllocationStatus.CALCULATED);
        assertThat(info.recognizedAt()).isEqualTo(RECOGNIZED_AT);
        assertThat(info.calculatedAt()).isEqualTo(NOW);
        assertThat(allocationRepository.saved).hasSize(1);
    }

    @Test
    @DisplayName("같은 요청이 다시 오면 새로 만들지 않고 이미 있는 배분을 돌려준다")
    void returnsExistingAllocationForSameRequest() {
        AllocationCreation first = service.create(command("1000"));

        AllocationCreation second = service.create(command("1000"));

        assertThat(second.created()).isFalse();
        assertThat(second.allocation().id()).isEqualTo(first.allocation().id());
        assertThat(allocationRepository.saved).hasSize(1);
    }

    @Test
    @DisplayName("기준액을 1000과 1000.00으로 보내도 같은 요청으로 본다")
    void treatsSameAmountWithDifferentScaleAsSameRequest() {
        AllocationCreation first = service.create(command("1000"));

        AllocationCreation second = service.create(command("1000.00"));

        assertThat(second.created()).isFalse();
        assertThat(second.allocation().id()).isEqualTo(first.allocation().id());
    }

    @Test
    @DisplayName("같은 주문 항목인데 기준액이 다르면 ALLOCATION_CONFLICT로 거절하고 기존 배분은 그대로다")
    void rejectsSameOrderItemWithDifferentAmount() {
        service.create(command("1000"));

        assertThatThrownBy(() -> service.create(command("2000")))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(SettlementErrorCode.ALLOCATION_CONFLICT));

        assertThat(allocationRepository.saved).hasSize(1);
        assertThat(allocationRepository.saved.get(0).getBasisAmount()).isEqualByComparingTo("1000");
    }

    @Test
    @DisplayName("같은 주문 항목인데 매출 인식 시각이 다르면 ALLOCATION_CONFLICT로 거절한다")
    void rejectsSameOrderItemWithDifferentRecognizedAt() {
        service.create(command("1000"));
        CreateAllocationCommand nextMonth = new CreateAllocationCommand(ORDER_ITEM, CREATOR,
            RevenueSourceType.RENTAL_SALE, new BigDecimal("1000"), Instant.parse("2027-01-01T00:00:00Z"));

        assertThatThrownBy(() -> service.create(nextMonth))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(SettlementErrorCode.ALLOCATION_CONFLICT));

        assertThat(allocationRepository.saved.get(0).getRecognizedAt()).isEqualTo(RECOGNIZED_AT);
    }

    @Test
    @DisplayName("매출 인식 시각은 마이크로초까지만 남긴다. 그보다 잘게 온 값만 다른 재전송은 같은 요청이다")
    void truncatesRecognizedAtToMicros() {
        Instant withNanos = Instant.parse("2026-12-15T01:00:00.123456789Z");
        CreateAllocationCommand first = new CreateAllocationCommand(ORDER_ITEM, CREATOR,
            RevenueSourceType.RENTAL_SALE, new BigDecimal("1000"), withNanos);

        AllocationCreation created = service.create(first);
        AllocationCreation again = service.create(first);

        assertThat(created.allocation().recognizedAt()).isEqualTo(Instant.parse("2026-12-15T01:00:00.123456Z"));
        assertThat(again.created()).isFalse();
    }

    @Test
    @DisplayName("조회할 때는 없었는데 저장에서 유니크 제약에 걸리면, 먼저 저장된 배분을 돌려준다")
    void returnsWinnerWhenSaveHitsUniqueConstraint() {
        // 동시에 온 다른 요청이 조회와 저장 사이에 먼저 저장한 상황
        Allocation winner = Allocation.calculate(ORDER_ITEM, CREATOR, RevenueSourceType.RENTAL_SALE,
            new BigDecimal("1000"), RECOGNIZED_AT, NOW);
        allocationRepository.insertedByOtherRequestBeforeSave = winner;

        AllocationCreation result = service.create(command("1000"));

        assertThat(result.created()).isFalse();
        assertThat(result.allocation().id()).isEqualTo(winner.getId());
        assertThat(allocationRepository.saved).hasSize(1);
    }

    @Test
    @DisplayName("유니크 제약에 걸렸는데 먼저 저장된 배분의 기준액이 다르면 ALLOCATION_CONFLICT로 거절한다")
    void rejectsWhenWinnerHasDifferentAmount() {
        allocationRepository.insertedByOtherRequestBeforeSave = Allocation.calculate(
            ORDER_ITEM, CREATOR, RevenueSourceType.RENTAL_SALE, new BigDecimal("2000"), RECOGNIZED_AT, NOW);

        assertThatThrownBy(() -> service.create(command("1000")))
            .isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(SettlementErrorCode.ALLOCATION_CONFLICT));
    }

    @Test
    @DisplayName("저장이 다른 이유로 실패해 읽어도 배분이 없으면 그 예외를 그대로 던진다")
    void rethrowsWhenNothingWasSaved() {
        allocationRepository.failSaveWithoutInserting = true;

        assertThatThrownBy(() -> service.create(command("1000")))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    // 같은 주문 항목·창작자에 기준액만 바꾼 요청
    private static CreateAllocationCommand command(String basisAmount) {
        return new CreateAllocationCommand(ORDER_ITEM, CREATOR, RevenueSourceType.RENTAL_SALE,
            new BigDecimal(basisAmount), RECOGNIZED_AT);
    }

    // 메모리에 담는 가짜 저장소. saved로 저장된 건수를 본다
    static class FakeAllocationRepository implements AllocationRepository {

        final List<Allocation> saved = new ArrayList<>();
        Allocation insertedByOtherRequestBeforeSave;    // 값이 있으면 save 때 이것이 먼저 들어가고 유니크 제약 위반이 난다
        boolean failSaveWithoutInserting;               // true면 save가 아무것도 넣지 않고 실패한다

        @Override
        public Optional<Allocation> findByOrderItemIdAndCreatorId(Long orderItemId, Long creatorId) {
            return saved.stream()
                .filter(a -> a.getOrderItemId().equals(orderItemId) && a.getCreatorId().equals(creatorId))
                .findFirst();
        }

        // 월 정산에서 쓰는 조회. 이 테스트에서는 부르지 않는다
        @Override
        public List<Long> findCreatorIdsWithCalculatedBefore(Instant end) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Allocation> findCalculatedByCreatorIdBefore(Long creatorId, Instant end) {
            throw new UnsupportedOperationException();
        }

        // 환불 보류에서 쓰는 조회. 이 테스트에서는 부르지 않는다
        @Override
        public List<Allocation> findByOrderItemId(Long orderItemId) {
            throw new UnsupportedOperationException();
        }

        // 지급에서 쓰는 조회. 이 테스트에서는 부르지 않는다
        @Override
        public List<Allocation> findAllByIds(List<UUID> ids) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Allocation save(Allocation allocation) {
            if (failSaveWithoutInserting) {
                throw new DataIntegrityViolationException("다른 제약 위반");
            }
            if (insertedByOtherRequestBeforeSave != null) {
                saved.add(insertedByOtherRequestBeforeSave);
                throw new DataIntegrityViolationException("uq_allocation_order_item_id_creator_id");
            }
            saved.add(allocation);
            return allocation;
        }
    }
}
