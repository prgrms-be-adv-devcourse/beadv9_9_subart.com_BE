package com.subart.content.music.domain;

import java.security.SecureRandom;
import java.util.UUID;

// UUID v7 생성기. 앞 48비트가 만든 시각(ms)이라 나중에 만든 값이 뒤에 정렬된다
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private UuidV7() {
    }

    public static UUID generate() {
        long millis = System.currentTimeMillis();
        long msb = (millis << 16) | 0x7000L | (RANDOM.nextLong() & 0x0FFFL);            // 시각 48비트 + 버전 7 + 난수 12비트
        long lsb = (RANDOM.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;     // 변형 비트 10 + 난수 62비트
        return new UUID(msb, lsb);
    }
}
