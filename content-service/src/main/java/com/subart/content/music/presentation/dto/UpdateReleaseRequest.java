package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateReleaseCommand;
import com.subart.content.music.domain.MusicReleaseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// 릴리스 수정 요청(F-M02). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "릴리스 수정 요청")
public record UpdateReleaseRequest(
    @Schema(description = "제목") @Size(max = 200) String title,
    @Schema(description = "릴리스 유형") MusicReleaseType releaseType,
    @Schema(description = "대표 장르 코드") @Size(max = 40) String genreCode,
    @Schema(description = "소개글") String description,
    @Schema(description = "릴리스 자체의 청소년 유해 표시") Boolean explicit
) {

    public UpdateReleaseCommand toCommand(UUID releaseId, UUID creatorId) {
        return new UpdateReleaseCommand(releaseId, creatorId, title, releaseType, genreCode, description, explicit);
    }
}
