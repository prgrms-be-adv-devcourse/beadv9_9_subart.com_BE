package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.domain.MusicCreditRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// 트랙 크레딧 한 줄. 목록의 순서가 표기 순서다.
@Schema(description = "트랙 크레딧")
public record TrackCreditRequest(
    @Schema(description = "참여 역할") @NotNull MusicCreditRole role,
    @Schema(description = "표기 이름") @NotBlank @Size(max = 100) String displayName,
    @Schema(description = "플랫폼 아티스트일 때 그 식별자") UUID artistId
) {

    public TrackCreditCommand toCommand() {
        return new TrackCreditCommand(role, displayName, artistId);
    }
}
