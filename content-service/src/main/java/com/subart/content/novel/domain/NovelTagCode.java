package com.subart.content.novel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 소설 태그 코드. NovelTag.code를 가리키는 값이다.
// 장르 코드와 같은 이유로 enum이 아니라 테이블(novel_tag)의 행으로 둔다(F-N11).
// 형식을 검사해 만드는 생성자는 태그를 받는 기능(시리즈 등록)에서 더한다.
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NovelTagCode {

    // nullable = false는 novel_series_tag의 한 행에 코드가 꼭 있다는 뜻이다. 태그가 없는 작품은 행이 없다
    @Column(name = "tag_code", nullable = false, length = 40)
    private String value;
}
