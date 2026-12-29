package com.subart.content.music.domain;

import com.subart.content.common.domain.AssignedIdEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicPlaybackEligibility extends AssignedIdEntity<MusicPlaybackEligibilityId> {

    @EmbeddedId
    private MusicPlaybackEligibilityId id;  // 복합 키 (user_id, track_id)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicEligibilitySource source;  // 자격의 원천

    @Column(nullable = false, unique = true)
    private UUID sourceRefId;               // PURCHASE면 order-service permanent_entitlement.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicEligibilityStatus status;  // 자격 상태

    @Column(nullable = false)
    private Instant grantedAt;              // 자격이 생긴 시각(원천 이벤트 기준)

    @Column
    private Instant suspendedAt;            // SUSPENDED로 바뀐 시각

    @Column
    private Instant revokedAt;              // REVOKED로 바뀐 시각

    @Column
    private Instant deliveryStartedAt;      // 제공 개시. 이번 소장 이후 첫 전곡 재생 허가 시각

    @Column(nullable = false)
    private UUID lastEventId;               // 마지막으로 반영한 원천 이벤트

    @Column(nullable = false)
    private long lastEventSequence;         // 원천 이벤트 순번. 더 작은 순번은 무시한다

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
