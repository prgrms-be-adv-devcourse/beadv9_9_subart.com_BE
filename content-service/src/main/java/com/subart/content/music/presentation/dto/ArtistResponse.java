package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.application.view.MusicArtistView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

// 아티스트 응답(F-M01, F-M08).
@Schema(description = "아티스트")
public record ArtistResponse(
    @Schema(description = "아티스트 식별자") UUID id,
    @Schema(description = "활동명") String name,
    @Schema(description = "소개") String bio,
    @Schema(description = "프로필 이미지 객체 키") String profileImageKey,
    @Schema(description = "장르 코드 목록") List<String> genreCodes
) {

    public static ArtistResponse from(MusicArtistInfo info) {
        return new ArtistResponse(
            info.id(),
            info.name(),
            info.bio(),
            info.profileImageKey(),
            info.genreCodes()
        );
    }

    public static ArtistResponse from(MusicArtistView view) {
        return new ArtistResponse(
            view.id(),
            view.name(),
            view.bio(),
            view.profileImageKey(),
            view.genreCodes()
        );
    }
}
