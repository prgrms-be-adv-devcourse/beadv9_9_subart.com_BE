package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.CreateArtistCommand;
import com.subart.content.music.domain.MusicArtist;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

// 아티스트 등록 요청(F-M01).
@Schema(description = "아티스트 등록 요청")
public record CreateArtistRequest(
    @Schema(description = "활동명. 1~100자. 같은 창작자 안에서 겹칠 수 없다", example = "새벽 라디오")
    @NotNull @HasVisibleText @Size(max = MusicArtist.MAX_NAME_LENGTH) @StorableText String name,

    @Schema(description = "소개. 1,000자 이하. 보내지 않아도 된다", example = "늦은 밤에 듣기 좋은 포크를 만듭니다.", nullable = true)
    @Size(max = MusicArtist.MAX_BIO_LENGTH) @StorableText String bio,

    @Schema(description = "장르 id 목록. 보내지 않아도 된다. 최대 3개이고 같은 장르를 두 번 넣을 수 없다. "
        + "GET /music/genres가 돌려주는 id만 쓸 수 있다", example = "[2, 3]", nullable = true)
    @Size(max = MusicArtist.MAX_GENRES) List<@NotNull Long> genreIds
) {

    public CreateArtistCommand toCommand(Long creatorId) {
        return new CreateArtistCommand(creatorId, name, bio, genreIds == null ? List.of() : List.copyOf(genreIds));
    }
}
