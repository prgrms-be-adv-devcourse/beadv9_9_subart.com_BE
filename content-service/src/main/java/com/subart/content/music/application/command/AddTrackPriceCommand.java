package com.subart.content.music.application.command;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙 가격 버전 추가(F-M06).
public record AddTrackPriceCommand(
    UUID trackId,
    UUID requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    BigDecimal amount,
    Instant effectiveAt  // 시행 시각. null이면 요청을 처리한 시각
) {
}
