package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicTrack {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID ownerCreatorId;            // 수익 귀속 창작자. user-service creators.id

    @Column(nullable = false)
    private UUID primaryArtistId;           // 대표 아티스트. MusicArtist.id

    @Column(nullable = false, length = 200)
    private String title;

    @Embedded
    private Isrc isrc;                      // 선택. 국제 표준 녹음 코드. 컬럼은 isrc

    @Column(length = 8)
    private String language;                // 선택. BCP-47 언어 태그. 연주곡은 비워 둔다

    @Embedded
    private MusicGenreCode genre;           // 선택. 컬럼은 genre_code

    @Column(columnDefinition = "text")
    private String lyrics;                  // 선택. 가사

    @Column(nullable = false)
    private boolean isExplicit;             // 청소년 유해 표시

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiDisclosure aiDisclosure;      // AI 창작물 표시

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicPublicationStatus status;  // 게시 상태

    @Column
    private UUID currentAudioVersionId;     // 현재 재생에 쓰는 음원 버전. 공개 전에는 비어 있을 수 있음

    @Column
    private UUID currentPriceVersionId;     // 현재 판매 가격 버전. 공개 전에는 비어 있을 수 있음

    @Column
    private Instant publishedAt;            // 처음 공개된 시각

    @Version
    @Column(nullable = false)
    private long revision;                  // 낙관적 잠금

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
