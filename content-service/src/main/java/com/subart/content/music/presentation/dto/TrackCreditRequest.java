package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.domain.MusicCreditRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// 트랙 크레딧 한 줄. 목록의 순서가 표기 순서다.
@Schema(description = "트랙 크레딧")
public record TrackCreditRequest(
    @Schema(description = "참여 역할", example = "COMPOSER")
    @NotNull MusicCreditRole role,

    @Schema(description = "표기 이름. 1~100자", example = "한새벽")
    @NotNull @HasVisibleText @Size(max = 100) @StorableText String displayName,

    @Schema(description = "플랫폼 아티스트일 때 그 식별자. 다른 창작자의 아티스트여도 된다", example = "0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d", nullable = true)
    UUID artistId
) {

    public TrackCreditCommand toCommand() {
        return new TrackCreditCommand(role, displayName, artistId);
    }
}
