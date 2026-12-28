package com.subart.common.id;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UuidV7Test {

    @Test
    @DisplayName("버전은 7이고 변형은 RFC 방식(2)이다")
    void hasVersion7AndRfcVariant() {
        UUID id = UuidV7.generate();

        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
    }

    @Test
    @DisplayName("앞 48비트는 만든 시각(ms)이다")
    void startsWithCreationTimeMillis() {
        long before = System.currentTimeMillis();
        UUID id = UuidV7.generate();
        long after = System.currentTimeMillis();

        long millis = id.getMostSignificantBits() >>> 16;

        assertThat(millis).isBetween(before, after);
    }

    @Test
    @DisplayName("나중에 만든 값은 먼저 만든 값보다 시각 부분이 작지 않다")
    void laterIdHasNoEarlierTime() throws InterruptedException {
        UUID first = UuidV7.generate();
        Thread.sleep(2);
        UUID second = UuidV7.generate();

        assertThat(second.getMostSignificantBits() >>> 16).isGreaterThan(first.getMostSignificantBits() >>> 16);
        assertThat(second.toString()).isGreaterThan(first.toString());
    }

    @Test
    @DisplayName("10000개를 만들어도 값이 겹치지 않는다")
    void generatesDistinctValues() {
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            ids.add(UuidV7.generate());
        }

        assertThat(ids).hasSize(10_000);
    }
}
