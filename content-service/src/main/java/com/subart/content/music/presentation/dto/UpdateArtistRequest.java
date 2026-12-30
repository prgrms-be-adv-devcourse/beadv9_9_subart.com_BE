package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateArtistCommand;
import com.subart.content.music.domain.MusicArtist;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// 아티스트 수정 요청(F-M01). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "아티스트 수정 요청. 보내지 않은(null) 항목은 바꾸지 않는다")
public record UpdateArtistRequest(
    @Schema(description = "활동명. 1~100자. 같은 창작자의 다른 아티스트와 겹칠 수 없다", example = "새벽 라디오 2", nullable = true)
    @HasVisibleText @Size(max = MusicArtist.MAX_NAME_LENGTH) @StorableText String name,

    @Schema(description = "소개. 1,000자 이하", example = "새벽에 녹음한 곡을 올립니다.", nullable = true)
    @Size(max = MusicArtist.MAX_BIO_LENGTH) @StorableText String bio,

    @Schema(description = "장르 id 목록. 보내면 장르 전체를 이 목록으로 바꾼다. 빈 배열이면 장르를 모두 지운다. "
        + "최대 3개이고 같은 장르를 두 번 넣을 수 없다. 새로 넣는 장르는 GET /music/genres가 돌려주는 id만 쓸 수 있다",
        example = "[3, 11]", nullable = true)
    @Size(max = MusicArtist.MAX_GENRES) List<@NotNull Long> genreIds
) {

    public UpdateArtistCommand toCommand(Long artistId, Long creatorId) {
        return new UpdateArtistCommand(artistId, creatorId, name, bio, genreIds == null ? null : List.copyOf(genreIds));
    }
}
