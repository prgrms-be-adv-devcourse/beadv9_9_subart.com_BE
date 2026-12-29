package com.subart.content.novel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 소설 장르 코드. NovelGenre.code를 가리키는 값이다.
// enum이 아니라 테이블(novel_genre)의 행으로 둔다. 운영이 서비스 중에 목록을 바꾸기 때문이다(F-N11).
// 장르를 더할 때는 행 하나를 넣는다. 코드와 CHECK는 바꾸지 않고, 없는 코드는 FK가 막는다.
// 형식을 검사해 만드는 생성자는 장르를 받는 기능(시리즈 등록)에서 더한다.
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelGenreCode {

    @Column(name = "genre_code", length = 40)
    private String value;
}
