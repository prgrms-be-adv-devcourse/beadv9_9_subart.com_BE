package com.subart.content.music.application.info;

import com.subart.content.music.domain.Currency;
import com.subart.content.music.domain.MusicTrackPriceVersion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// 트랙 가격 버전을 추가한 결과. 가격은 고치지 않고 버전을 더한다.
public record MusicTrackPriceInfo(
    UUID id,
    UUID trackId,
    BigDecimal amount,
    Currency currency,
    UUID policyVersionId,
    Instant effectiveAt,
    UUID createdByCreatorId
) {

    public static MusicTrackPriceInfo from(MusicTrackPriceVersion price) {
        return new MusicTrackPriceInfo(
            price.getId(),
            price.getTrack().getId(),
            price.getPrice().getAmount(),
            price.getPrice().getCurrency(),
            price.getPolicyVersionId(),
            price.getEffectiveAt(),
            price.getCreatedByCreatorId()
        );
    }
}
