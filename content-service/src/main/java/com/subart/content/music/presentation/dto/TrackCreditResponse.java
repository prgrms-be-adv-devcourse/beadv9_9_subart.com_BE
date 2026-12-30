package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicTrackCreditInfo;
import com.subart.content.music.application.view.MusicTrackCreditView;
import com.subart.content.music.domain.MusicCreditRole;
import io.swagger.v3.oas.annotations.media.Schema;

// 트랙 크레딧 응답.
@Schema(description = "트랙 크레딧")
public record TrackCreditResponse(
    @Schema(description = "참여 역할", example = "COMPOSER") MusicCreditRole role,
    @Schema(description = "표기 이름", example = "한새벽") String displayName,
    @Schema(description = "플랫폼 아티스트일 때 그 식별자. 아니면 null", example = "3", nullable = true) Long artistId
) {

    public static TrackCreditResponse from(MusicTrackCreditInfo info) {
        return new TrackCreditResponse(
            info.role(),
            info.displayName(),
            info.artistId()
        );
    }

    public static TrackCreditResponse from(MusicTrackCreditView view) {
        return new TrackCreditResponse(
            view.role(),
            view.displayName(),
            view.artistId()
        );
    }
}
