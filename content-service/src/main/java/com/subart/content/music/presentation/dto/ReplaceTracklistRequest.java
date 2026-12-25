package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.ReplaceTracklistCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

// 트랙리스트 전체 교체 요청(F-M02).
@Schema(description = "트랙리스트 교체 요청")
public record ReplaceTracklistRequest(
    @Schema(description = "릴리스를 읽을 때 받은 revision. 그 사이 바뀌었으면 409") @NotNull Long revision,
    @Schema(description = "트랙리스트 전체") @NotNull List<@Valid TracklistEntryRequest> entries
) {

    public ReplaceTracklistCommand toCommand(UUID releaseId, UUID creatorId) {
        return new ReplaceTracklistCommand(releaseId, creatorId, revision,
            entries.stream().map(TracklistEntryRequest::toCommand).toList());
    }
}
