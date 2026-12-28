package com.subart.content.music.domain;

import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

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

    // 트랙의 addPrice만 만든다. 그래서 public을 붙이지 않는다. 만든 뒤에 바꾸는 메서드는 두지 않는다.
    MusicTrackPriceVersion(MusicTrack track, Money price, UUID policyVersionId, Instant effectiveAt) {
        this.id = UuidV7.generate();
        this.track = track;
        this.price = price;
        this.policyVersionId = policyVersionId;
        this.effectiveAt = effectiveAt;
        this.createdByCreatorId = track.getOwnerCreatorId();    // 가격은 소유 창작자만 정한다
    }

    boolean isSame(Money price, UUID policyVersionId) {
        return this.price.equals(price) && this.policyVersionId.equals(policyVersionId);
    }
}
