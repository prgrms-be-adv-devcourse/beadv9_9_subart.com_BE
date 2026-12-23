package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrackNumber implements Serializable {

    @Column(name = "disc_no", nullable = false)
    private short discNo;                   // 디스크 번호. 1부터

    @Column(name = "track_no", nullable = false)
    private short trackNo;                  // 디스크 안의 트랙 번호. 1부터
}
