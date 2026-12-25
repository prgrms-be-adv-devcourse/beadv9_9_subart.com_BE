package com.subart.content.music.application;

import com.subart.content.music.application.view.MusicGenreView;
import com.subart.content.music.domain.MusicGenreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 장르 조회(F-M19). 입력이 없어서 Command를 두지 않는다.
@Service
public class MusicGenreQueryService {

    private final MusicGenreRepository genres;

    public MusicGenreQueryService(MusicGenreRepository genres) {
        this.genres = genres;
    }

    // 새로 고를 수 있는 장르를 표시 순서대로 돌려준다.
    @Transactional(readOnly = true)
    public List<MusicGenreView> findActiveGenres() {
        return genres.findActiveInDisplayOrder().stream()
            .map(MusicGenreView::from)
            .toList();
    }
}
