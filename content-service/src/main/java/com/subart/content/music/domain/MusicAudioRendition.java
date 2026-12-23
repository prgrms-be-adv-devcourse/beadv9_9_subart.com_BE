package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"audio_version_id", "kind", "bitrate_kbps"}))
public class MusicAudioRendition {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "audio_version_id", nullable = false, updatable = false)
    private MusicAudioVersion audioVersion;     // 소속 음원 버전

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicRenditionKind kind;        // 재생본 종류

    @Column(nullable = false, length = 16)
    private String codec;                   // AAC_LC

    @Column(nullable = false)
    private int bitrateKbps;                // FULL 256·128, PREVIEW 128

    @Column(nullable = false)
    private String manifestObjectKey;       // .m3u8 위치

    @Column(nullable = false)
    private String pathPrefix;              // CDN 경로 접두. /full/{audioVersionId}/ 또는 /preview/{audioVersionId}/

    @Column(nullable = false)
    private boolean encrypted;              // 세그먼트 암호화 여부. FULL만 암호화한다

    @Column
    private String keyObjectKey;            // 선택. AES-128 키 위치. FULL만

    @Column(nullable = false)
    private int segmentDurationMs;          // HLS 세그먼트 길이(ms)

    @Column(nullable = false)
    private long totalBytes;                // CDN 비용 추정용

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
