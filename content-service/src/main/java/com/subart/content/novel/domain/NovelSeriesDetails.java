package com.subart.content.novel.domain;

// 작품 정보 묶음. 작품을 만들 때와 고칠 때 함께 쓴다. 규칙은 NovelSeries가 검사한다.
// 고칠 때도 모든 항목을 채워 넘긴다. 바꾸지 않을 항목에는 지금 값을 넣고, 소개를 지우려면 null을 넣는다.
public record NovelSeriesDetails(
    String title,
    String description,         // 선택
    Long genreId,               // 대표 장르 하나. NovelGenre.id
    NovelSerializationStatus serializationStatus,
    boolean explicit
) {
}
