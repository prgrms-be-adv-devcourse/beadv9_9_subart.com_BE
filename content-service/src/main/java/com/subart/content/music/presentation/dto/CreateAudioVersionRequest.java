package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.CreateAudioVersionCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// 음원 버전 만들기 요청(F-M03·04·05). 업로드 URL을 받기 전에 낸다.
@Schema(description = "음원 버전 만들기 요청")
public record CreateAudioVersionRequest(
    @Schema(description = "올릴 파일의 크기(바이트)") @NotNull Long declaredSizeBytes,
    @Schema(description = "미리듣기 시작 위치(ms)") @NotNull Integer previewStartMs,
    @Schema(description = "미리듣기 길이(ms)") @NotNull Integer previewDurationMs,
    @Schema(description = "권리 확인") @NotNull @Valid RightsDeclarationRequest rights
) {

    public CreateAudioVersionCommand toCommand(UUID trackId, UUID creatorId) {
        return new CreateAudioVersionCommand(trackId, creatorId, declaredSizeBytes, previewStartMs, previewDurationMs,
            rights.toCommand());
    }
}
