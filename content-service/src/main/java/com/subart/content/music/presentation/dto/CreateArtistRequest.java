package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.CreateArtistCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 아티스트 등록 요청(F-M01).
@Schema(description = "아티스트 등록 요청")
public record CreateArtistRequest(
    @Schema(description = "활동명") @NotBlank @Size(max = 100) String name,
    @Schema(description = "소개") String bio,
    @Schema(description = "장르 코드 목록") List<@NotBlank @Size(max = 40) String> genreCodes
) {

    public CreateArtistCommand toCommand(UUID creatorId) {
        return new CreateArtistCommand(creatorId, name, bio, genreCodes == null ? List.of() : List.copyOf(genreCodes));
    }
}
