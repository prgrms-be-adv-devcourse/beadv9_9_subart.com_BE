package com.subart.content.common.application;

import com.subart.common.event.EventMessage;
import com.subart.content.common.domain.InboxConsumer;
import com.subart.content.common.domain.InboxEvent;
import com.subart.content.common.domain.InboxEventRepository;
import com.subart.content.common.domain.InboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

// 받은 이벤트를 inbox_event에 남기고, 이미 처리한 이벤트인지 알려 준다.
// 업무 데이터를 바꾸는 트랜잭션에 참여한다(MANDATORY). 데이터만 바뀌고 기록이 없으면 같은 이벤트를 두 번 반영하고, 그 반대면 한 번도 반영하지 않는다.
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class InboxEventRecorder {

    private final InboxEventRepository inboxEventRepository;
    private final JsonMapper jsonMapper;

    // 같은 이벤트를 두 곳에서 동시에 처리하면 둘 다 false를 받을 수 있다. 그때는 늦게 저장하는 쪽이 UNIQUE에 걸려 취소되고, 다시 시도하면 true를 받는다
    public boolean isProcessed(EventMessage<?> message, InboxConsumer consumer) {
        return inboxEventRepository.exists(message.eventId(), consumer);
    }

    public void record(EventMessage<?> message, InboxConsumer consumer, InboxStatus status) {
        inboxEventRepository.save(InboxEvent.record(message, jsonMapper.writeValueAsString(message.payload()), consumer, status));
    }
}
