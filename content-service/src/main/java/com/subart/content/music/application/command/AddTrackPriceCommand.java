package com.subart.content.music.application.command;

import java.math.BigDecimal;
import java.util.UUID;

// 트랙 가격 버전 추가(F-M06).
public record AddTrackPriceCommand(
    UUID trackId,
    Long requesterCreatorId,  // 요청한 창작자. 소유자인지 확인한다
    BigDecimal amount
) {
}
