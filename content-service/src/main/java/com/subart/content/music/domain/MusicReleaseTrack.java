package com.subart.content.music.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"release_id", "track_id"}))
public class MusicReleaseTrack {

    @EmbeddedId
    private MusicReleaseTrackId id;         // 복합 키 (release_id, disc_no, track_no)

    @MapsId("releaseId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "release_id", nullable = false, updatable = false)
    private MusicRelease release;           // 소속 릴리스

    @Column(nullable = false)
    private UUID trackId;                   // 수록한 트랙. MusicTrack.id
}
