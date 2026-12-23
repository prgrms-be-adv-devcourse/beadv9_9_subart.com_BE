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
@Immutable // 권리 확인은 고치지 않고 다시 내면 새 행이 생긴다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"audio_version_id", "declared_at"}))
public class MusicRightsDeclaration {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audio_version_id", nullable = false, updatable = false)
    private MusicAudioVersion audioVersion;     // 소속 음원 버전

    @Column(nullable = false)
    private UUID trackId;                   // 음원 버전의 트랙. MusicTrack.id

    @Column(nullable = false)
    private UUID declaredByCreatorId;       // 확인한 창작자. user-service creators.id

    @Column(nullable = false)
    private boolean ownsCompositionRights;  // 작사·작곡 권리 보유(본인 또는 크레딧의 공동 저작자)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicTrustSociety trustSociety;     // 신탁 단체. NONE이 아니면 발매 보류(MP-04)

    @Column(nullable = false)
    private boolean ownsRecordingRights;    // 음반제작자 권리(녹음물) 보유

    @Column(nullable = false)
    private boolean usesThirdPartySamples;  // 다른 사람의 음원·샘플 사용 여부

    @Column
    private Boolean samplesCleared;         // 선택. 샘플 이용허락 확보 여부. 샘플을 쓰지 않으면 비워 둔다

    @Column(nullable = false)
    private boolean releasedElsewhere;      // 다른 플랫폼·유통사 발매 여부. 창작자 자기 신고

    @Column
    private Instant priorReleaseAckAt;      // 선택. 재등록 책임 고지를 확인한 시각(BR-M18)

    @Column(nullable = false)
    private UUID policyVersionId;           // 동의한 업로드 약관 버전. policy-service policy_versions.id

    @Column(nullable = false)
    private Instant declaredAt;             // 확인 시각. 같은 음원 버전에서 겹치지 않는다
}
