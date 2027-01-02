package com.subart.content.novel.application;

import com.subart.content.common.application.CorrelationIds;
import com.subart.content.novel.domain.ChangedBy;
import com.subart.content.novel.domain.NovelChangeHistory;
import com.subart.content.novel.domain.NovelChangeHistoryRepository;
import com.subart.content.novel.domain.NovelHistoryAction;
import com.subart.content.novel.domain.NovelHistoryTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

// 변경 이력을 남긴다. 소설 데이터를 바꾸는 서비스가 그 쓰기와 함께 부른다.
@Component
@RequiredArgsConstructor
public class NovelHistoryRecorder {

    private final NovelChangeHistoryRepository novelChangeHistoryRepository;
    private final JsonMapper jsonMapper;

    // before와 after에는 바뀐 항목만 이름과 값으로 넣는다. 새로 만들었으면 before가, 지웠으면 after가 null이다.
    // 원고 본문, 개인정보, 토큰은 넣지 않는다(BR-N43).
    // MANDATORY: 이미 열린 트랜잭션에서만 부를 수 있다. 데이터만 바뀌고 이력이 빠지거나 그 반대가 되지 않게 한다(BR-N40).
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(NovelHistoryTarget targetType, Long targetId, NovelHistoryAction action,
                       Map<String, Object> before, Map<String, Object> after, ChangedBy changedBy) {
        novelChangeHistoryRepository.save(NovelChangeHistory.record(
            targetType, targetId, action, toJson(before), toJson(after), changedBy, CorrelationIds.current()));
    }

    private String toJson(Map<String, Object> data) {
        return data == null ? null : jsonMapper.writeValueAsString(data);
    }
}
