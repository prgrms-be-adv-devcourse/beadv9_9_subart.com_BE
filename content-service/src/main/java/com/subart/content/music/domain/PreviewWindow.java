package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PreviewWindow {

    @Column(name = "preview_start_ms", nullable = false)
    private int startMs;                    // 미리듣기 시작 위치(ms)

    @Column(name = "preview_duration_ms", nullable = false)
    private int durationMs;                 // 미리듣기 길이(ms). 15~60초, 트랙 길이의 절반 이하
}
