package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoudnessProfile {

    @Column(name = "integrated_lufs", precision = 5, scale = 2)
    private BigDecimal integratedLufs;      // ITU-R BS.1770 통합 음량

    @Column(name = "true_peak_dbtp", precision = 5, scale = 2)
    private BigDecimal truePeakDbtp;        // 트루 피크(dBTP)

    @Column(name = "playback_gain_db", precision = 5, scale = 2)
    private BigDecimal playbackGainDb;      // 목표 -14 LUFS 재생 보정값. 원본은 바꾸지 않는다
}
