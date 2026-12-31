package com.subart.content.novel.application;

import com.subart.content.common.application.CorrelationIds;
import com.subart.content.novel.domain.ChangedBy;
import com.subart.content.novel.domain.NovelHistoryAction;
import com.subart.content.novel.domain.NovelHistoryTarget;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 변경 이력이 실제 DB에 남는 모양과, 데이터를 바꾼 트랜잭션과 함께 저장되고 함께 취소되는지 본다.
// Docker가 떠 있어야 한다. 커밋해야 볼 수 있어서 되돌리지 않는다. 대신 테스트마다 다른 대상을 쓴다.
@Testcontainers
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NovelHistoryRecorderTest {

    private static final String REQUEST = "0b9b7a52-5a0f-4c1e-8a55-0d6d7c1f2a33";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private NovelHistoryRecorder novelHistoryRecorder;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void clearRequestNumber() {
        MDC.clear();
    }

    @Test
    @DisplayName("바뀐 항목을 JSON으로, 요청 번호와 함께 남긴다")
    void savesHistory() {
        MDC.put(CorrelationIds.MDC_KEY, REQUEST);

        transaction.executeWithoutResult(status -> novelHistoryRecorder.record(NovelHistoryTarget.SERIES, 101L, NovelHistoryAction.UPDATED,
            Map.of("title", "달빛 여관"), Map.of("title", "별빛 여관"), ChangedBy.creator(7L)));

        Map<String, Object> saved = jdbcTemplate.queryForMap("select before_data ->> 'title' as before_title, after_data ->> 'title' as after_title,"
            + " actor_type, actor_user_id, correlation_id::text as correlation_id from novel_change_history where target_id = 101");
        assertEquals("달빛 여관", saved.get("before_title"));
        assertEquals("별빛 여관", saved.get("after_title"));
        assertEquals("CREATOR", saved.get("actor_type"));
        assertEquals(7L, saved.get("actor_user_id"));
        assertEquals(REQUEST, saved.get("correlation_id"));
    }

    @Test
    @DisplayName("새로 만든 일의 이력은 바뀌기 전 값이 비어 있다")
    void savesCreationWithoutBefore() {
        transaction.executeWithoutResult(status -> novelHistoryRecorder.record(NovelHistoryTarget.UNIT, 102L, NovelHistoryAction.CREATED,
            null, Map.of("title", "첫 손님", "rentalPrice", 500), ChangedBy.creator(7L)));

        assertNull(jdbcTemplate.queryForObject("select before_data::text from novel_change_history where target_id = 102", String.class));
        assertEquals("500", jdbcTemplate.queryForObject("select after_data ->> 'rentalPrice' from novel_change_history where target_id = 102", String.class));
    }

    @Test
    @DisplayName("데이터를 바꾸던 트랜잭션이 취소되면 이력도 남지 않는다")
    void rollsBackWithChange() {
        transaction.executeWithoutResult(status -> {
            novelHistoryRecorder.record(NovelHistoryTarget.SERIES, 103L, NovelHistoryAction.UPDATED, null, Map.of("title", "별빛 여관"), ChangedBy.creator(7L));
            status.setRollbackOnly();
        });

        assertEquals(0, jdbcTemplate.queryForObject("select count(*) from novel_change_history where target_id = 103", Integer.class));
    }

    @Test
    @DisplayName("트랜잭션 없이 부르면 거절한다")
    void rejectsCallOutsideTransaction() {
        assertThrows(IllegalTransactionStateException.class, () -> novelHistoryRecorder.record(NovelHistoryTarget.SERIES, 104L,
            NovelHistoryAction.UPDATED, null, Map.of("title", "별빛 여관"), ChangedBy.creator(7L)));
    }
}
