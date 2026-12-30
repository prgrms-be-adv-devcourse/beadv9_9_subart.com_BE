package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.command.CreateTrackCommand;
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

// 트랙 등록 요청(F-M04).
// 형식의 맨 앞에 붙인 "|"는 "빈 문자열이거나"라는 뜻이다. 비워 보낸 선택 항목은 보내지 않은 것과 같다.
@Schema(description = "트랙 등록 요청")
public record CreateTrackRequest(
    @Schema(description = "대표 아티스트의 식별자. 요청한 창작자의 아티스트여야 한다", example = "0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d")
    @NotNull UUID primaryArtistId,

    @Schema(description = "제목. 1~200자", example = "첫차")
    @NotNull @HasVisibleText @Size(max = 200) @StorableText String title,

    @Schema(description = "국제 표준 녹음 코드(ISRC). 하이픈은 있어도 되고 없어도 된다. 플랫폼에서 겹칠 수 없다", example = "KR-A40-26-00001", nullable = true)
    @Pattern(regexp = "|" + Isrc.FORMAT, message = "ISRC의 형식이 아닙니다") String isrc,

    @Schema(description = "가사 언어. BCP-47 태그. 8자 이하", example = "ko", nullable = true)
    @Size(max = 8) @Pattern(regexp = "|" + MusicTrack.LANGUAGE_FORMAT, message = "언어 태그의 형식이 아닙니다") String language,

    @Schema(description = "대표 장르 코드. GET /music/genres가 돌려주는 code만 쓸 수 있다", example = "folk", nullable = true)
    @Pattern(regexp = "|" + MusicGenreCode.FORMAT, message = "장르 코드의 형식이 아닙니다") String genreCode,

    @Schema(description = "가사. 20,000자 이하", example = "새벽 네 시의 정류장", nullable = true)
    @Size(max = 20_000) @StorableText String lyrics,

    @Schema(description = "연주곡이면 true. 연주곡에는 가사와 가사 언어를 넣을 수 없다", example = "false")
    @NotNull Boolean inst,

    @Schema(description = "청소년 유해 표시", example = "false")
    @NotNull Boolean explicit,

    @Schema(description = "AI 창작물 표시", example = "NOT_DECLARED")
    @NotNull AiDisclosure aiDisclosure,

    @Schema(description = "크레딧 목록. 순서대로 표기한다. 최대 50개. 같은 역할에 같은 이름을 두 번 넣을 수 없다", nullable = true)
    @Size(max = 50) List<@NotNull @Valid TrackCreditRequest> credits
) {

    public CreateTrackCommand toCommand(Long creatorId) {
        return new CreateTrackCommand(creatorId, primaryArtistId, title, isrc, language, genreCode, lyrics, inst, explicit,
            aiDisclosure, credits == null ? List.of() : credits.stream().map(TrackCreditRequest::toCommand).toList());
    }
}
