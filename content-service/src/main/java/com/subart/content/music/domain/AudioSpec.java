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
public class AudioSpec {

    @Column(name = "detected_format", length = 16)
    private String format;                  // 판별한 형식. WAV / FLAC / AIFF / MP3

    @Column(name = "sample_rate_hz")
    private Integer sampleRateHz;           // 샘플레이트(Hz). 44100~192000

    @Column(name = "bit_depth")
    private Short bitDepth;                 // 선택. PCM 비트 깊이. MP3 같은 손실 압축 원본은 비워 둔다

    @Column(name = "channels")
    private Short channels;                 // 채널 수. 1(모노) 또는 2(스테레오)

    @Column(name = "duration_ms")
    private Integer durationMs;             // 길이(ms). 30초~20분
}
