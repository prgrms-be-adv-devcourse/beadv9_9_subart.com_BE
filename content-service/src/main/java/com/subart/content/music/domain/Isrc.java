package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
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
public class Isrc {

    // US-RC1-76-07839 또는 USRC17607839. 요청 검증도 이 형식을 쓴다
    public static final String FORMAT = "[A-Z]{2}-?[A-Z0-9]{3}-?[0-9]{2}-?[0-9]{5}";

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "isrc", length = 12, unique = true)
    private String value;                   // 국제 표준 녹음 코드. 하이픈 없는 12자로 저장한다

    public Isrc(String value) {
        if (value == null || !value.matches(FORMAT))
            throw new BusinessException(MusicErrorCode.ISRC_INVALID);
        this.value = value.replace("-", "");            // US-RC1-76-07839 → USRC17607839
    }
}
