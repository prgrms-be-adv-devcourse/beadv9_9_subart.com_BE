package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateGenreCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

// 장르 수정 요청(F-M19, 관리자). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "장르 수정 요청")
public record UpdateGenreRequest(
    @Schema(description = "화면에 보이는 이름") @Size(max = 60) String name,
    @Schema(description = "표시 순서") Short sortOrder,
    @Schema(description = "새로 고를 수 있는지") Boolean active
) {

    public UpdateGenreCommand toCommand(Long genreId) {
        return new UpdateGenreCommand(genreId, name, sortOrder, active);
    }
}
