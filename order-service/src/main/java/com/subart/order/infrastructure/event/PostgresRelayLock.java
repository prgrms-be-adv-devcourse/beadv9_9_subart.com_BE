package com.subart.order.infrastructure.event;

import com.subart.order.application.event.RelayLock;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// PostgreSQL의 advisory lock으로 구현한다. 테이블이나 행이 아니라 약속한 번호를 잠그는 기능이다.
// 트랜잭션이 끝나면 DB가 잠금을 푼다. 서버가 꺼져 연결이 끊겨도 풀리므로 만료 시간을 정하지 않아도 된다
@Component
@RequiredArgsConstructor
class PostgresRelayLock implements RelayLock {

    private static final long LOCK_ID = 211;        // 이 DB에서 advisory lock을 더 쓰게 되면 다른 번호를 고른다

    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void runIfAcquired(Runnable task) {
        if (Boolean.TRUE.equals(jdbcTemplate.queryForObject("SELECT pg_try_advisory_xact_lock(?)", Boolean.class, LOCK_ID)))
            task.run();
    }
}
