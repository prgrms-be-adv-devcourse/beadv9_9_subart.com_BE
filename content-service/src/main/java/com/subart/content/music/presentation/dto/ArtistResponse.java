package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.application.view.MusicArtistView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

// 아티스트 응답(F-M01, F-M08).
@Schema(description = "아티스트")
public record ArtistResponse(
    @Schema(description = "아티스트 식별자", example = "0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d") UUID id,
    @Schema(description = "활동명", example = "새벽 라디오") String name,
    @Schema(description = "소개. 없으면 null", example = "늦은 밤에 듣기 좋은 포크를 만듭니다.", nullable = true) String bio,
    @Schema(description = "프로필 이미지의 객체 키. 이미지를 아직 받지 않아서 지금은 늘 null이다", nullable = true) String profileImageKey,
    @Schema(description = "장르 코드 목록. 없으면 빈 배열", example = "[\"folk\", \"indie_pop\"]") List<String> genreCodes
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
