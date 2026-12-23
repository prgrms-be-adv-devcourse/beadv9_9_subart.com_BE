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
@Immutable // 재생 허가는 바꾸지 않는 발급 기록이다
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicPlaybackGrant {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;                    // 허가를 받은 회원. user-service users.id

    @Column(nullable = false)
    private UUID trackId;                   // 트랙. MusicTrack.id

    @Column(nullable = false)
    private UUID audioVersionId;            // 허가한 음원 버전. MusicAudioVersion.id

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicPlaybackScope scope;       // 허가 범위

    @Embedded
    private PlaybackResource resource;      // 리소스 경로와 만료. 컬럼은 resource_path, expires_at

    @Column(nullable = false)
    private Instant issuedAt;               // 발급 시각
}
