package com.subart.content.music.domain;

import com.subart.common.id.UuidV7;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(
    columnNames = {"track_id", "role", "display_name"}))
public class MusicTrackCredit {

    @Id
    private UUID id;                        // 만들 때 UuidV7.generate()로 채운다

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "track_id", nullable = false, updatable = false)
    private MusicTrack track;               // 소속 트랙

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MusicCreditRole role;           // 참여 역할

    @Column(nullable = false, length = 100)
    private String displayName;             // 표기 이름. 플랫폼 밖 참여자도 가능

    @Column
    private Long artistId;                  // 선택. 플랫폼 아티스트면 MusicArtist.id

    @Column(nullable = false)
    private short sortOrder;                // 표기 순서. 작은 값이 먼저

    // 트랙만 만들고 고친다. 그래서 public을 붙이지 않는다.
    MusicTrackCredit(MusicTrack track, MusicTrackCreditLine line, int sortOrder) {
        this.id = UuidV7.generate();
        this.track = track;
        this.role = line.role();
        this.displayName = line.displayName();
        change(line.artistId(), sortOrder);
    }

    // 역할과 표기 이름은 바꾸지 않는다. 이 둘이 다르면 다른 크레딧이다.
    void change(Long artistId, int sortOrder) {
        this.artistId = artistId;
        this.sortOrder = (short) sortOrder;
    }

    boolean isFor(MusicTrackCreditLine line) {
        return role == line.role() && displayName.equals(line.displayName());
    }
}
