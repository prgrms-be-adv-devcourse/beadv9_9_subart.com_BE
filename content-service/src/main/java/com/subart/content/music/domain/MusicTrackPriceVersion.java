package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Immutable // 가격은 고치지 않고 새 버전을 추가한다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"track_id", "effective_at"}))
public class MusicTrackPriceVersion {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;                        // 주문 항목이 스냅샷으로 참조한다

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "track_id", nullable = false, updatable = false)
    private MusicTrack track;               // 소속 트랙

    @Embedded
    private Money price;                    // 소장 가격. 컬럼은 price_amount, currency

    @Column(nullable = false)
    private UUID policyVersionId;           // 가격 정책 버전. policy-service policy_versions.id

    @Column(nullable = false)
    private Instant effectiveAt;            // 시행 시각. 같은 트랙에서 겹치지 않는다

    @Column(nullable = false)
    private UUID createdByCreatorId;        // 가격을 정한 창작자. user-service creators.id
}
