package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.CreateReleaseCommand;
import com.subart.content.music.domain.MusicReleaseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 릴리스 작성 요청(F-M02).
@Schema(description = "릴리스 작성 요청")
public record CreateReleaseRequest(
    @Schema(description = "대표 아티스트") @NotNull Long artistId,
    @Schema(description = "제목") @NotBlank @Size(max = 200) String title,
    @Schema(description = "릴리스 유형") @NotNull MusicReleaseType releaseType,
    @Schema(description = "대표 장르 id") Long genreId,
    @Schema(description = "소개글") String description,
    @Schema(description = "릴리스 자체의 청소년 유해 표시") @NotNull Boolean explicit
) {

    public CreateReleaseCommand toCommand(Long creatorId) {
        return new CreateReleaseCommand(creatorId, artistId, title, releaseType, genreId, description, explicit);
    }
}
