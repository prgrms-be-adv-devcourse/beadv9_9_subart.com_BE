package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.music.application.view.MusicArtistView;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// 아티스트 조회(F-M08). 입력이 식별자 하나여서 Command를 두지 않는다.
@Service
public class MusicArtistQueryService {

    private final MusicArtistRepository artists;

    public MusicArtistQueryService(MusicArtistRepository artists) {
        this.artists = artists;
    }

    // 아티스트 하나를 돌려준다. 없으면 ARTIST_NOT_FOUND.
    // 장르는 트랜잭션 안에서 View로 옮길 때 읽는다.
    @Transactional(readOnly = true)
    public MusicArtistView getArtist(UUID artistId) {
        return artists.findById(artistId)
            .map(MusicArtistView::from)
            .orElseThrow(() -> new BusinessException(MusicErrorCode.ARTIST_NOT_FOUND));
    }
}
