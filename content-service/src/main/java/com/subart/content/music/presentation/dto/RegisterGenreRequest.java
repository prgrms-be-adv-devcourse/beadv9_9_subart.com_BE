package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.RegisterGenreCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 장르 등록 요청(F-M19, 관리자).
@Schema(description = "장르 등록 요청")
public record RegisterGenreRequest(
    @Schema(description = "장르 코드. 등록한 뒤에는 바꾸지 못한다") @NotBlank @Size(max = 40) String code,
    @Schema(description = "화면에 보이는 이름") @NotBlank @Size(max = 60) String name,
    @Schema(description = "표시 순서. 작은 값이 먼저") @NotNull Short sortOrder
) {

    public RegisterGenreCommand toCommand() {
        return new RegisterGenreCommand(code, name, sortOrder);
    }
}
