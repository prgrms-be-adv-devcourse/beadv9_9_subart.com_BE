package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicReleaseTrackInfo;
import com.subart.content.music.application.view.MusicReleaseTrackView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

// 릴리스 수록곡 응답.
@Schema(description = "릴리스 수록곡")
public record ReleaseTrackResponse(
    @Schema(description = "디스크 번호") short discNo,
    @Schema(description = "디스크 안의 트랙 번호") short trackNo,
    @Schema(description = "수록한 트랙") UUID trackId
) {

    public static ReleaseTrackResponse from(MusicReleaseTrackInfo info) {
        return new ReleaseTrackResponse(
            info.discNo(),
            info.trackNo(),
            info.trackId()
        );
    }

    public static ReleaseTrackResponse from(MusicReleaseTrackView view) {
        return new ReleaseTrackResponse(
            view.discNo(),
            view.trackNo(),
            view.trackId()
        );
    }
}
