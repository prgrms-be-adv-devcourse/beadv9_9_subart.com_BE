package com.subart.content.music.application.view;

import com.subart.content.music.domain.Currency;
import com.subart.content.music.domain.MusicTrackPriceVersion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙의 현재 가격. 버전 식별자와 금액은 언제나 같은 가격 버전에서 함께 나온다.
public record MusicTrackPriceView(
    UUID id,
    BigDecimal amount,
    Currency currency,
    Instant effectiveAt
) {
    public static MusicTrackPriceView from(MusicTrackPriceVersion price) {
        return new MusicTrackPriceView(
            price.getId(),
            price.getPrice().getAmount(),
            price.getPrice().getCurrency(),
            price.getEffectiveAt()
        );
    }
}
