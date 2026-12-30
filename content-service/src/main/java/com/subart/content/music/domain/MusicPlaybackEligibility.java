package com.subart.content.music.domain;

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
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"user_id", "track_id"}))
public class MusicPlaybackEligibility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                        // 저장할 때 DB가 매긴다

    @Column(nullable = false, updatable = false)
    private Long userId;                    // 소장한 회원. user-service users.id. 회원과 트랙의 짝은 하나뿐이다

    @Column(nullable = false, updatable = false)
    private Long trackId;                   // 소장한 트랙. MusicTrack.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicEligibilitySource source;  // 자격의 원천

    @Column(nullable = false, unique = true)
    private Long sourceRefId;               // PURCHASE면 order-service permanent_entitlement.id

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
