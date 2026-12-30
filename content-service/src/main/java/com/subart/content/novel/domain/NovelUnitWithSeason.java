package com.subart.content.novel.domain;

// 회차와, 그 회차를 팔 수 있는지 판단할 때 함께 필요한 것. 회차는 시즌을 id로만 가리키므로 조회할 때 짝지어 읽는다.
public record NovelUnitWithSeason(
    NovelUnit unit,
    NovelSeason season,         // unit이 속한 시즌. 무료 범위를 안다
    Long ownerCreatorId         // 작품의 주인. NovelSeries.ownerCreatorId
) {
}
