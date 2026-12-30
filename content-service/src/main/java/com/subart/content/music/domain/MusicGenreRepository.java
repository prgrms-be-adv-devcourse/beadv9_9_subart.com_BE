package com.subart.content.music.domain;

import java.util.Collection;
import java.util.List;

// 장르 저장소. 구현은 infrastructure의 어댑터가 한다.
public interface MusicGenreRepository {

    // 새로 고를 수 있는(활성) 장르를 표시 순서대로 돌려준다.
    List<MusicGenre> findActiveInDisplayOrder();

    // 주어진 코드 가운데 새로 고를 수 있는(활성) 장르만 돌려준다. 없는 코드와 꺼 둔 장르는 빠진다.
    List<MusicGenre> findActiveByCodes(Collection<String> codes);

    // 주어진 id 가운데 새로 고를 수 있는(활성) 장르만 돌려준다. 없는 id와 꺼 둔 장르는 빠진다.
    List<MusicGenre> findActiveByIds(Collection<Long> ids);
}
