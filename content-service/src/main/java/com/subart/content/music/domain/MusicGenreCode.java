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
public class MusicGenreCode {
    @Column(name = "genre_code", length = 40)
    private String value;

    public MusicGenreCode(String value) {
        if (value == null || !value.matches("^[a-z][a-z0-9_]{1,39}$"))
            throw new IllegalArgumentException("장르 코드 형식 오류");
        this.value = value;
    }
}
