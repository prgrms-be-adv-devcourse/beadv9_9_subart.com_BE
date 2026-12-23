package com.subart.content.music.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Fingerprint {

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "fingerprint")
    private int[] values;                   // Chromaprint 음향 지문. 32비트 정수 배열, 앞 120초
}
