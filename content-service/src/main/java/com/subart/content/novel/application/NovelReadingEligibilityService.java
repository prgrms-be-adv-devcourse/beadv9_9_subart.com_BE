package com.subart.content.novel.application;

import com.subart.common.error.BusinessException;
import com.subart.common.event.EntitlementGranted;
import com.subart.common.event.EntitlementStatusChanged;
import com.subart.common.event.EventMessage;
import com.subart.content.common.application.InboxEventRecorder;
import com.subart.content.common.domain.InboxConsumer;
import com.subart.content.common.domain.InboxStatus;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelReadingEligibility;
import com.subart.content.novel.domain.NovelReadingEligibilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 대여 이용권의 이벤트를 열람 자격에 반영한다. 자격을 바꾸는 일과 받은 이벤트를 적는 일을 한 트랜잭션에 둔다.
@Service
@RequiredArgsConstructor
public class NovelReadingEligibilityService {

    private static final InboxConsumer CONSUMER = InboxConsumer.NOVEL_READING_ELIGIBILITY;

    private final NovelReadingEligibilityRepository novelReadingEligibilityRepository;
    private final InboxEventRecorder inboxEventRecorder;

    // 이용권이 생겼다. 자격을 만든다.
    @Transactional
    public void grant(EventMessage<EntitlementGranted> message) {
        if (inboxEventRecorder.isProcessed(message, CONSUMER))
            return;

        EntitlementGranted granted = message.payload();
        boolean isNew = novelReadingEligibilityRepository.findForUpdate(granted.rentalEntitlementId()).isEmpty();
        if (isNew) {
            novelReadingEligibilityRepository.save(NovelReadingEligibility.grant(granted.rentalEntitlementId(), granted.memberId(),
                granted.unitId(), message.occurredAt(), granted.startsAt(), granted.endsAt(), message.sequence()));
        }
        record(message, isNew);
    }

    // PG가 환불을 거절해 이용권이 되돌아왔다.
    @Transactional
    public void restore(EventMessage<EntitlementStatusChanged> message) {
        if (inboxEventRecorder.isProcessed(message, CONSUMER))
            return;
        record(message, find(message).restore(message.sequence()));
    }

    // 이용권을 회수했다.
    @Transactional
    public void revoke(EventMessage<EntitlementStatusChanged> message) {
        if (inboxEventRecorder.isProcessed(message, CONSUMER))
            return;
        record(message, find(message).revoke(message.occurredAt(), message.sequence()));
    }

    // 자격이 없으면 생성 이벤트가 아직 처리되지 않은 것이다. 이 오류를 받은 쪽은 잠시 뒤 다시 시도한다.
    private NovelReadingEligibility find(EventMessage<EntitlementStatusChanged> message) {
        return novelReadingEligibilityRepository.findForUpdate(message.payload().rentalEntitlementId())
            .orElseThrow(() -> new BusinessException(NovelErrorCode.READING_ELIGIBILITY_NOT_FOUND));
    }

    private void record(EventMessage<?> message, boolean applied) {
        inboxEventRecorder.record(message, CONSUMER, applied ? InboxStatus.APPLIED : InboxStatus.IGNORED);
    }
}
