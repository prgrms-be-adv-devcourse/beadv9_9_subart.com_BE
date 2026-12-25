package com.subart.content.music.application.info;

import com.subart.content.music.domain.MusicEligibilitySource;
import com.subart.content.music.domain.MusicEligibilityStatus;
import com.subart.content.music.domain.MusicPlaybackEligibility;

import java.time.Instant;
import java.util.UUID;

// 재생 자격을 반영한 결과. 원본은 order-service의 소장 이용권이다.
public record MusicPlaybackEligibilityInfo(
    UUID userId,
    UUID trackId,
    MusicEligibilitySource source,
    UUID sourceRefId,
    MusicEligibilityStatus status,
    Instant grantedAt,
    Instant suspendedAt,
    Instant revokedAt,
    Instant deliveryStartedAt,
    UUID lastEventId,
    long lastEventSequence,
    Instant updatedAt
) {

    public static MusicPlaybackEligibilityInfo from(MusicPlaybackEligibility eligibility) {
        return new MusicPlaybackEligibilityInfo(
            eligibility.getId().getUserId(),
            eligibility.getId().getTrackId(),
            eligibility.getSource(),
            eligibility.getSourceRefId(),
            eligibility.getStatus(),
            eligibility.getGrantedAt(),
            eligibility.getSuspendedAt(),
            eligibility.getRevokedAt(),
            eligibility.getDeliveryStartedAt(),
            eligibility.getLastEventId(),
            eligibility.getLastEventSequence(),
            eligibility.getUpdatedAt()
        );
    }
}
