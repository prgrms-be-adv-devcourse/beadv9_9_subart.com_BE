package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

// music_playback_eligibility의 복합 키 (user_id, track_id)
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MusicPlaybackEligibilityId implements Serializable {

    @Column(name = "user_id", nullable = false)
    private UUID userId;                    // 소장한 회원. user-service users.id

    @Column(name = "track_id", nullable = false)
    private UUID trackId;                   // 소장한 트랙. MusicTrack.id
}
