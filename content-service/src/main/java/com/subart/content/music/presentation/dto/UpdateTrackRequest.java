package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.command.UpdateTrackCommand;
import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.MusicGenreCode;
import com.subart.content.music.domain.MusicTrack;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 트랙 수정 요청(F-M04). 보내지 않은 항목은 바꾸지 않는다.
// 형식의 맨 앞에 붙인 "|"는 "빈 문자열이거나"라는 뜻이다. 빈 문자열을 보내면 그 항목을 지운다.
@Schema(description = "트랙 수정 요청. 보내지 않은(null) 항목은 바꾸지 않는다")
public record UpdateTrackRequest(
    @Schema(description = "제목. 1~200자. 지울 수 없다", example = "첫차 (Remastered)", nullable = true)
    @HasVisibleText @Size(max = 200) @StorableText String title,

    @Schema(description = "국제 표준 녹음 코드(ISRC). 빈 문자열이면 지운다", example = "KR-A40-26-00001", nullable = true)
    @Pattern(regexp = "|" + Isrc.FORMAT, message = "ISRC의 형식이 아닙니다") String isrc,

    @Schema(description = "가사 언어. BCP-47 태그. 8자 이하. 빈 문자열이면 지운다", example = "ko", nullable = true)
    @Size(max = 8) @Pattern(regexp = "|" + MusicTrack.LANGUAGE_FORMAT, message = "언어 태그의 형식이 아닙니다") String language,

    @Schema(description = "대표 장르 코드. 새로 고르는 코드는 GET /music/genres가 돌려주는 code여야 한다. 빈 문자열이면 지운다", example = "folk", nullable = true)
    @Pattern(regexp = "|" + MusicGenreCode.FORMAT, message = "장르 코드의 형식이 아닙니다") String genreCode,

    @Schema(description = "가사. 20,000자 이하. 빈 문자열이면 지운다", example = "새벽 네 시의 정류장", nullable = true)
    @Size(max = 20_000) @StorableText String lyrics,

    @Schema(description = "연주곡이면 true. 가사가 있는 트랙을 연주곡으로 바꾸려면 lyrics와 language를 빈 문자열로 함께 보낸다", example = "false", nullable = true)
    Boolean inst,

    @Schema(description = "청소년 유해 표시", example = "true", nullable = true)
    Boolean explicit,

    @Schema(description = "AI 창작물 표시", example = "DECLARED_AI", nullable = true)
    AiDisclosure aiDisclosure,

    @Schema(description = "크레딧 목록. 보내면 전체를 이 목록으로 바꾼다. 빈 배열이면 모두 지운다. 최대 50개", nullable = true)
    @Size(max = 50) List<@NotNull @Valid TrackCreditRequest> credits
) {

    public UpdateTrackCommand toCommand(UUID trackId, UUID creatorId) {
        return new UpdateTrackCommand(trackId, creatorId, title, isrc, language, genreCode, lyrics, inst, explicit,
            aiDisclosure, credits == null ? null : credits.stream().map(TrackCreditRequest::toCommand).toList());
    }
}
