package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlaybackResource {

    @Column(name = "resource_path", nullable = false)
    private String path;                    // 서명 쿠키 정책의 리소스 경로. /full/{audioVersionId}/*

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;              // 만료 시각. 발급보다 뒤이고 발급 + 3시간 이하
}
