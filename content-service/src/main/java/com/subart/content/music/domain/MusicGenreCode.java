package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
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
public class MusicGenreCode {

    public static final String FORMAT = "^[a-z][a-z0-9_]{1,39}$";     // 요청 검증도 이 형식을 쓴다

    @Column(name = "genre_code", length = 40)
    private String value;

    public MusicGenreCode(String value) {
        if (value == null || !value.matches(FORMAT))
            throw new BusinessException(MusicErrorCode.GENRE_CODE_INVALID);
        this.value = value;
    }
}
