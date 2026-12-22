package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"track_id", "role", "display_name"}))
public class MusicTrackCredit {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "track_id", nullable = false, updatable = false)
    private MusicTrack track;               // 소속 트랙

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicCreditRole role;           // 참여 역할

    @Column(nullable = false, length = 100)
    private String displayName;             // 표기 이름. 플랫폼 밖 참여자도 가능

    @Column
    private UUID artistId;                  // 선택. 플랫폼 아티스트면 MusicArtist.id

    @Column(nullable = false)
    private short sortOrder;                // 표기 순서. 작은 값이 먼저
}
