package com.subart.content.music.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

// music_release_track의 복합 키 (release_id, disc_no, track_no)
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicReleaseTrackId implements Serializable {

    private UUID releaseId;                 // 소속 릴리스. 컬럼은 MusicReleaseTrack.release의 release_id

    @Embedded
    private TrackNumber number;             // 컬럼은 disc_no, track_no
}
