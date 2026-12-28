package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateTrackCommand;
import com.subart.content.music.domain.AiDisclosure;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 트랙 수정 요청(F-M04). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "트랙 수정 요청")
public record UpdateTrackRequest(
    @Schema(description = "제목") @Size(max = 200) String title,
    @Schema(description = "국제 표준 녹음 코드") String isrc,
    @Schema(description = "가사 언어. BCP-47 태그") @Size(max = 8) String language,
    @Schema(description = "대표 장르 코드") @Size(max = 40) String genreCode,
    @Schema(description = "가사") String lyrics,
    @Schema(description = "연주곡이면 true. 연주곡에는 가사와 가사 언어를 넣을 수 없다") Boolean inst,
    @Schema(description = "청소년 유해 표시") Boolean explicit,
    @Schema(description = "AI 창작물 표시") AiDisclosure aiDisclosure,
    @Schema(description = "크레딧 목록. 보내면 전체를 이 목록으로 바꾼다") List<@Valid TrackCreditRequest> credits
) {

    public UpdateTrackCommand toCommand(UUID trackId, UUID creatorId) {
        return new UpdateTrackCommand(trackId, creatorId, title, isrc, language, genreCode, lyrics, inst, explicit,
            aiDisclosure, credits == null ? null : credits.stream().map(TrackCreditRequest::toCommand).toList());
    }
}
