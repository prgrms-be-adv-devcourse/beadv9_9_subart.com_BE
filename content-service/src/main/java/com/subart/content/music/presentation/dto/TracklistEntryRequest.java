package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.TracklistEntryCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// 트랙리스트 한 줄.
@Schema(description = "트랙리스트 한 줄")
public record TracklistEntryRequest(
    @Schema(description = "디스크 번호. 1부터") @NotNull Short discNo,
    @Schema(description = "디스크 안의 트랙 번호. 1부터") @NotNull Short trackNo,
    @Schema(description = "수록할 트랙") @NotNull UUID trackId
) {

    public TracklistEntryCommand toCommand() {
        return new TracklistEntryCommand(discNo, trackNo, trackId);
    }
}
