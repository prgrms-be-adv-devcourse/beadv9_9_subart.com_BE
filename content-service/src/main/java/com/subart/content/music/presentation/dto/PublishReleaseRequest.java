package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.PublishReleaseCommand;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

// 발매 요청(F-M07).
@Schema(description = "발매 요청")
public record PublishReleaseRequest(
    @Schema(description = "예약 발매 시각. 보내지 않으면 바로 발매한다") Instant releaseAt
) {

    public PublishReleaseCommand toCommand(UUID releaseId, UUID creatorId) {
        return new PublishReleaseCommand(releaseId, creatorId, releaseAt);
    }
}
