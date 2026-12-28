package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.CreateTrackCommand;
import com.subart.content.music.domain.AiDisclosure;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 트랙 등록 요청(F-M04).
@Schema(description = "트랙 등록 요청")
public record CreateTrackRequest(
    @Schema(description = "대표 아티스트") @NotNull UUID primaryArtistId,
    @Schema(description = "제목") @NotBlank @Size(max = 200) String title,
    @Schema(description = "국제 표준 녹음 코드") String isrc,
    @Schema(description = "가사 언어. BCP-47 태그") @Size(max = 8) String language,
    @Schema(description = "대표 장르 코드") @Size(max = 40) String genreCode,
    @Schema(description = "가사") String lyrics,
    @Schema(description = "연주곡이면 true. 연주곡에는 가사와 가사 언어를 넣을 수 없다") @NotNull Boolean inst,
    @Schema(description = "청소년 유해 표시") @NotNull Boolean explicit,
    @Schema(description = "AI 창작물 표시") @NotNull AiDisclosure aiDisclosure,
    @Schema(description = "크레딧 목록") List<@Valid TrackCreditRequest> credits
) {

    public CreateTrackCommand toCommand(UUID creatorId) {
        return new CreateTrackCommand(creatorId, primaryArtistId, title, isrc, language, genreCode, lyrics, inst, explicit,
            aiDisclosure, credits == null ? List.of() : credits.stream().map(TrackCreditRequest::toCommand).toList());
    }
}
