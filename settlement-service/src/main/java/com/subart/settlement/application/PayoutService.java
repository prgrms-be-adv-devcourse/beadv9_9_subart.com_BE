package com.subart.settlement.application;

import com.subart.settlement.domain.Allocation;
import com.subart.settlement.domain.AllocationRepository;
import com.subart.settlement.domain.MonthlySettlement;
import com.subart.settlement.domain.MonthlySettlementItem;
import com.subart.settlement.domain.MonthlySettlementRepository;
import com.subart.settlement.domain.MonthlySettlementStatus;
import com.subart.settlement.domain.PayoutEntry;
import com.subart.settlement.domain.PayoutEntryRepository;
import com.subart.settlement.domain.PayoutRequest;
import com.subart.settlement.domain.PayoutRequestRepository;
import com.subart.settlement.domain.PayoutRequestStatus;
import com.subart.settlement.domain.SettlementPeriod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

// 확정한 정산서를 지급하고, 실패한 지급을 다시 보내고, 결과를 모르는 지급의 결과를 조회한다.
//
// 지급 한 건은 세 단계로 나뉜다.
//   1) 보낼 준비를 DB에 남긴다(트랜잭션)  2) 지급사를 호출한다(트랜잭션 밖)  3) 결과를 DB에 남긴다(트랜잭션)
// 지급사 호출을 트랜잭션 안에 두면 응답을 기다리는 동안 DB 연결과 잠금을 붙잡는다.
// 또 호출 뒤에 트랜잭션이 되돌려지면 돈은 나갔는데 기록이 없어진다. 그래서 먼저 기록을 커밋하고 호출한다
@Service
public class PayoutService {

    private static final Logger log = LoggerFactory.getLogger(PayoutService.class);

    private final MonthlySettlementRepository settlementRepository;
    private final AllocationRepository allocationRepository;
    private final PayoutRequestRepository payoutRequestRepository;
    private final PayoutEntryRepository payoutEntryRepository;
    private final PayoutGateway payoutGateway;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public PayoutService(MonthlySettlementRepository settlementRepository,
                         AllocationRepository allocationRepository,
                         PayoutRequestRepository payoutRequestRepository,
                         PayoutEntryRepository payoutEntryRepository,
                         PayoutGateway payoutGateway,
                         TransactionTemplate transactionTemplate,
                         Clock clock) {
        this.settlementRepository = settlementRepository;
        this.allocationRepository = allocationRepository;
        this.payoutRequestRepository = payoutRequestRepository;
        this.payoutEntryRepository = payoutEntryRepository;
        this.payoutGateway = payoutGateway;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    // 지급 예정일이 된 READY 정산서를 지급한다. 이번 실행이 처리한 정산서를 돌려준다.
    // 다시 실행해도 된다. 한 번 지급을 시작한 정산서는 READY가 아니라서 다시 잡히지 않는다
    public List<PayoutInfo> payDue() {
        LocalDate today = LocalDate.now(clock.withZone(SettlementPeriod.ZONE));     // 지급 예정일은 한국 날짜로 본다
        List<UUID> settlementIds = settlementRepository.findReadyIdsScheduledOnOrBefore(today);
        return forEach("지급", settlementIds, this::pay);
    }

    // 실패한(FAILED) 지급 요청을 다시 보낸다. 결과를 모르는(UNKNOWN) 요청은 건드리지 않는다
    public List<PayoutInfo> retryFailed() {
        List<UUID> requestIds = payoutRequestRepository.findIdsByStatus(PayoutRequestStatus.FAILED);
        return forEach("지급 재처리", requestIds, this::retry);
    }

    // 결과를 모르는(UNKNOWN) 지급 요청의 결과를 지급사에 조회해 반영한다. 돈을 다시 보내지 않는다
    public List<PayoutInfo> inquireUnknown() {
        List<UUID> requestIds = payoutRequestRepository.findIdsByStatus(PayoutRequestStatus.UNKNOWN);
        return forEach("지급 결과 조회", requestIds, this::inquire);
    }

    // 정산서 한 건을 지급한다. 처리하지 않았으면 null
    private PayoutInfo pay(UUID settlementId) {
        // 1. 보낼 준비를 한 트랜잭션으로 남긴다
        Prepared prepared = transactionTemplate.execute(status -> prepare(settlementId));
        if (prepared == null) {
            return null;
        }
        // 2. 0원 정산서는 보낼 돈이 없어 여기서 끝난다
        if (prepared.sending() == null) {
            return prepared.closed();
        }
        // 3. 지급사에 보내고 결과를 남긴다
        return send(prepared.sending());
    }

    // 정산서를 지급 중으로 바꾸고 지급 요청을 만든다
    private Prepared prepare(UUID settlementId) {
        MonthlySettlement settlement = settlementRepository.findById(settlementId).orElseThrow();

        // 1. 목록을 읽은 뒤 다른 실행이 먼저 처리했으면 건너뛴다
        if (settlement.getStatus() != MonthlySettlementStatus.READY) {
            return null;
        }

        // 2. 정산금이 0원이면 지급 요청 없이 바로 끝낸다. 배분도 지급 완료로 바꾼다
        if (settlement.getTotalAmount().signum() == 0) {
            settlement.closeWithoutPayout();
            settleAllocations(settlement);
            settlementRepository.save(settlement);
            return new Prepared(PayoutInfo.of(settlement, null), null);
        }

        // 3. 정산서를 PROCESSING으로 바꾼다. 동시에 실행한 다른 요청이 있으면 한쪽은 여기서 버전 충돌이 난다
        settlement.startPayout();
        settlementRepository.save(settlement);

        // 4. 지급 요청을 만들어 저장한다. 한 정산서에 지급 요청은 하나다(유니크 제약 obligation_key).
        //    보내기 전에 PROCESSING으로 남겨 두어야, 보낸 뒤 서버가 죽어도 "보냈을 수 있다"는 기록이 남는다
        PayoutRequest request = PayoutRequest.forSettlement(settlement.getId(), settlement.getTotalAmount(), clock.instant());
        request.startProcessing();
        payoutRequestRepository.save(request);

        return new Prepared(null, Sending.of(request, settlement));
    }

    // 실패한 지급 요청 한 건을 다시 보낸다
    private PayoutInfo retry(UUID requestId) {
        // 1. 멱등 키를 새로 만들고 PROCESSING으로 남긴다. 같은 키로 보내면 지급사가 앞의 실패를 그대로 돌려준다
        Sending sending = transactionTemplate.execute(status -> {
            PayoutRequest request = payoutRequestRepository.findById(requestId).orElseThrow();
            if (request.getStatus() != PayoutRequestStatus.FAILED) {
                return null;    // 다른 실행이 먼저 다시 보냈다
            }
            MonthlySettlement settlement = settlementRepository.findById(request.getMonthlySettlementId()).orElseThrow();
            request.retry(clock.instant());
            request.startProcessing();
            payoutRequestRepository.save(request);
            return Sending.of(request, settlement);
        });
        if (sending == null) {
            return null;
        }
        // 2. 지급사에 보내고 결과를 남긴다
        return send(sending);
    }

    // 결과를 모르는 지급 요청 한 건의 결과를 조회한다
    private PayoutInfo inquire(UUID requestId) {
        // 1. 보낼 때 쓴 멱등 키를 읽는다
        String providerRequestKey = transactionTemplate.execute(status ->
            payoutRequestRepository.findById(requestId)
                .filter(request -> request.getStatus() == PayoutRequestStatus.UNKNOWN)
                .map(PayoutRequest::getProviderRequestKey)
                .orElse(null));
        if (providerRequestKey == null) {
            return null;
        }
        // 2. 같은 키로 지급사에 결과를 묻는다(트랜잭션 밖). 조회도 실패하면 모르는 채로 둔다
        PayoutResult result;
        try {
            result = payoutGateway.inquire(providerRequestKey);
        } catch (RuntimeException e) {
            log.warn("지급 결과 조회 실패: requestId={}", requestId, e);
            result = PayoutResult.unknown();
        }
        // 3. 결과를 남긴다
        PayoutResult inquired = result;
        return transactionTemplate.execute(status -> applyResult(requestId, inquired));
    }

    // 지급사에 보내고 결과를 DB에 남긴다
    private PayoutInfo send(Sending sending) {
        // 1. 지급사 호출(트랜잭션 밖). 예외가 나면 돈이 나갔는지 알 수 없으므로 실패가 아니라 모름으로 본다
        PayoutResult result;
        try {
            result = payoutGateway.transfer(sending.providerRequestKey(), sending.creatorId(), sending.amount());
        } catch (RuntimeException e) {
            log.warn("지급사 호출 중 오류: requestId={}", sending.requestId(), e);
            result = PayoutResult.unknown();
        }

        // 2. 결과를 남긴다. 남기다 실패하면 지급 요청을 UNKNOWN으로 돌려 결과 조회가 다시 집어 가게 한다.
        //    그대로 두면 돈은 나갔는데 PROCESSING에 멈춘 요청이 된다
        PayoutResult received = result;
        try {
            return transactionTemplate.execute(status -> applyResult(sending.requestId(), received));
        } catch (RuntimeException e) {
            log.error("지급 결과를 남기지 못함. UNKNOWN으로 남김: requestId={}, result={}", sending.requestId(), received.status(), e);
            return transactionTemplate.execute(status -> applyResult(sending.requestId(), PayoutResult.unknown()));
        }
    }

    // 지급사의 결과를 지급 요청·원장·정산서·배분에 반영한다. 한 트랜잭션 안에서 부른다
    private PayoutInfo applyResult(UUID requestId, PayoutResult result) {
        PayoutRequest request = payoutRequestRepository.findById(requestId).orElseThrow();
        MonthlySettlement settlement = settlementRepository.findById(request.getMonthlySettlementId()).orElseThrow();

        // 1. 이미 결과가 반영된 요청이면(동시에 조회한 다른 실행) 그대로 돌려준다
        if (request.getStatus() != PayoutRequestStatus.PROCESSING && request.getStatus() != PayoutRequestStatus.UNKNOWN) {
            return PayoutInfo.of(settlement, request);
        }

        switch (result.status()) {
            // 2. 성공: 지급 요청 SUCCEEDED, 원장에 한 줄, 정산서 PAID, 배분 SETTLED
            case SUCCEEDED -> {
                request.succeed(result.providerTransferId());
                payoutRequestRepository.save(request);
                payoutEntryRepository.save(PayoutEntry.transfer(request, clock.instant()));
                settlement.markPaid();
                settleAllocations(settlement);
                settlementRepository.save(settlement);
            }
            // 3. 실패: 지급 요청만 FAILED로. 정산서는 PROCESSING에 남아 재처리를 기다린다
            case FAILED -> {
                request.fail();
                payoutRequestRepository.save(request);
            }
            // 4. 모름: UNKNOWN으로 남긴다. 조회했는데도 모르면 그대로 둔다
            case UNKNOWN -> {
                if (request.getStatus() == PayoutRequestStatus.PROCESSING) {
                    request.markUnknown();
                    payoutRequestRepository.save(request);
                }
            }
        }
        return PayoutInfo.of(settlement, request);
    }

    // 정산서에 든 배분을 지급 완료(SETTLED)로 바꾼다. 트랜잭션이 끝날 때 함께 저장된다.
    // 지급에서 제외한 항목(환불 보류 중이거나 환불된 배분)은 지급하지 않았으므로 건드리지 않는다
    private void settleAllocations(MonthlySettlement settlement) {
        List<UUID> allocationIds = settlement.getItems().stream()
            .filter(item -> !item.isExcluded())
            .map(MonthlySettlementItem::getAllocationId)
            .toList();
        for (Allocation allocation : allocationRepository.findAllByIds(allocationIds)) {
            allocation.settle();
        }
    }

    // 대상을 하나씩 처리한다. 한 건이 실패해도 나머지는 계속한다
    private List<PayoutInfo> forEach(String job, List<UUID> ids, Function<UUID, PayoutInfo> action) {
        List<PayoutInfo> result = new ArrayList<>();
        for (UUID id : ids) {
            try {
                PayoutInfo info = action.apply(id);
                if (info != null) {
                    result.add(info);
                }
            } catch (DataIntegrityViolationException | OptimisticLockingFailureException e) {
                // 동시에 실행한 다른 요청이 이 건을 먼저 처리했다. 이쪽 트랜잭션은 되돌려졌으므로 건너뛴다
                log.warn("{}을(를) 건너뜀: id={}, 원인={}", job, id, e.getClass().getSimpleName());
            } catch (RuntimeException e) {
                log.error("{} 중 오류. 이 건을 건너뛰고 계속함: id={}", job, id, e);
            }
        }
        return result;
    }

    // 지급사에 보낼 내용. 트랜잭션 밖으로 들고 나가므로 엔터티가 아니라 값만 담는다
    private record Sending(UUID requestId, String providerRequestKey, Long creatorId, BigDecimal amount) {

        static Sending of(PayoutRequest request, MonthlySettlement settlement) {
            return new Sending(request.getId(), request.getProviderRequestKey(),
                settlement.getCreatorId(), request.getRequestedAmount());
        }
    }

    // 준비 단계의 결과. 0원이라 바로 끝났으면 closed, 지급사에 보낼 것이 있으면 sending이 채워진다
    private record Prepared(PayoutInfo closed, Sending sending) {
    }
}
