package com.subart.content.music.domain;

import java.util.List;

// 장르 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface MusicGenreRepository {

    // 새로 고를 수 있는(활성) 장르를 표시 순서대로 돌려준다.
    List<MusicGenre> findActiveInDisplayOrder();
}
