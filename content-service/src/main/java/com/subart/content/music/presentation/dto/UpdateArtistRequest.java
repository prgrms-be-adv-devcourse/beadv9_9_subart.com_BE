package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateArtistCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 아티스트 수정 요청(F-M01). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "아티스트 수정 요청")
public record UpdateArtistRequest(
    @Schema(description = "활동명") @Size(max = 100) String name,
    @Schema(description = "소개") String bio,
    @Schema(description = "장르 코드 목록. 보내면 전체를 이 목록으로 바꾼다") List<@NotBlank @Size(max = 40) String> genreCodes
) {

    public UpdateArtistCommand toCommand(UUID artistId, UUID creatorId) {
        return new UpdateArtistCommand(artistId, creatorId, name, bio, genreCodes == null ? null : List.copyOf(genreCodes));
    }
}
