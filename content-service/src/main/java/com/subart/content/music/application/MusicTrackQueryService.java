package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.music.application.view.MusicTrackView;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicTrackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// 트랙 조회(F-M08).
@Service
public class MusicTrackQueryService {

    private final MusicTrackRepository tracks;

    public MusicTrackQueryService(MusicTrackRepository tracks) {
        this.tracks = tracks;
    }

    // 트랙과 현재 가격을 돌려준다. 없거나 볼 수 없는 트랙이면 TRACK_NOT_FOUND.
    // 볼 수 없다고 따로 알리지 않는다. 알리면 아직 공개하지 않은 트랙이 있다는 것이 드러난다.
    // requesterCreatorId는 비회원이면 null이다.
    @Transactional(readOnly = true)
    public MusicTrackView getTrack(UUID trackId, UUID requesterCreatorId) {
        return tracks.findById(trackId)
            .filter(track -> track.isVisibleTo(requesterCreatorId))
            .map(MusicTrackView::from)
            .orElseThrow(() -> new BusinessException(MusicErrorCode.TRACK_NOT_FOUND));
    }
}
