package com.subart.settlement.application;

import com.subart.common.error.BusinessException;
import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.SettlementErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

// 매출 확정을 받아 배분을 만든다.
// 같은 요청이 두 번 와도 배분은 하나만 생긴다. 호출하는 쪽(주문·결제)이 응답을 못 받아 다시 보내도 안전해야 한다
@Service
public class AllocationCommandService {

    private final AllocationRepository allocationRepository;
    private final Clock clock;      // 배분 계산 시각. 테스트에서 고정하려고 주입받는다

    public AllocationCommandService(AllocationRepository allocationRepository, Clock clock) {
        this.allocationRepository = allocationRepository;
        this.clock = clock;
    }

    // 메서드에 @Transactional을 붙이지 않는다. 조회와 저장이 각각 저장소의 트랜잭션으로 돈다.
    // 하나로 묶으면 4번에서 유니크 제약에 걸렸을 때 트랜잭션 전체가 되돌리기로 표시되어,
    // 이미 있는 배분을 다시 읽어 돌려줄 수 없다. 쓰는 것이 INSERT 한 번뿐이라 묶지 않아도 중간 상태가 남지 않는다
    public AllocationCreation create(CreateAllocationCommand command) {
        // DB의 시각은 마이크로초까지 저장한다. 그보다 잘게 온 값은 저장하면 달라지므로 먼저 맞춘다.
        // 맞추지 않으면 같은 요청을 다시 보냈을 때 저장된 시각과 달라 다른 요청으로 보인다
        Instant recognizedAt = command.recognizedAt().truncatedTo(ChronoUnit.MICROS);

        // 1. 이미 배분했는지 본다
        Optional<Allocation> existing = allocationRepository.findByOrderItemIdAndCreatorId(
            command.orderItemId(), command.creatorId());

        // 2. 이미 있으면 같은 요청인지 확인한다
        if (existing.isPresent()) {
            return existingAllocation(existing.get(), command, recognizedAt);
        }

        // 3. 없으면 계산해서 저장한다
        Allocation allocation = Allocation.calculate(
            command.orderItemId(),
            command.creatorId(),
            command.revenueSourceType(),
            command.basisAmount(),
            recognizedAt,
            clock.instant());
        try {
            Allocation saved = allocationRepository.save(allocation);
            return new AllocationCreation(AllocationInfo.from(saved), true);
        } catch (DataIntegrityViolationException e) {
            // 4. 같은 요청 두 개가 동시에 와서 둘 다 1번을 통과하면, 늦은 쪽이 유니크 제약에 걸려 여기로 온다.
            //    먼저 저장된 배분을 읽어 2번과 똑같이 처리한다. 읽어도 없으면 다른 제약에 걸린 것이므로 그대로 던진다
            Allocation winner = allocationRepository.findByOrderItemIdAndCreatorId(
                command.orderItemId(), command.creatorId()).orElseThrow(() -> e);
            return existingAllocation(winner, command, recognizedAt);
        }
    }

    // 이미 있는 배분이 이번 요청과 같은 내용이면 그대로 돌려주고, 다르면 거절한다.
    // 같은 내용: 기준액, 매출 유형, 매출 인식 시각이 모두 같다.
    // 앞의 둘은 창작자 몫을 정하고, 시각은 어느 달 정산에 들어갈지를 정한다
    private AllocationCreation existingAllocation(Allocation found, CreateAllocationCommand command, Instant recognizedAt) {
        boolean sameAmount = found.getBasisAmount().compareTo(command.basisAmount()) == 0;
        boolean sameType = found.getRevenueSourceType() == command.revenueSourceType();
        boolean sameRecognizedAt = found.getRecognizedAt().equals(recognizedAt);
        if (!sameAmount || !sameType || !sameRecognizedAt) {
            throw new BusinessException(SettlementErrorCode.ALLOCATION_CONFLICT);
        }
        return new AllocationCreation(AllocationInfo.from(found), false);
    }
}
