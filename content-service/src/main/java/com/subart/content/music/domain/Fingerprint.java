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

    // 배열은 복사해서 내준다. 그대로 내주면 받은 쪽이 원소를 바꿔 지문이 달라질 수 있다.
    // 클래스의 @Getter가 만드는 getValues()를 대신한다.
    public int[] getValues() {
        return values == null ? null : values.clone();
    }
}
