package com.subart.content.music.presentation.dto;

import com.subart.content.music.application.command.UpdateArtistCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// 아티스트 수정 요청(F-M01). 보내지 않은 항목은 바꾸지 않는다.
@Schema(description = "아티스트 수정 요청. 보내지 않은(null) 항목은 바꾸지 않는다")
public record UpdateArtistRequest(
    @Schema(description = "활동명. 1~100자. 같은 창작자의 다른 아티스트와 겹칠 수 없다", example = "새벽 라디오 2", nullable = true)
    // 보냈다면 공백만으로는 안 된다. (?s)가 없으면 줄바꿈이 든 이름까지 거절해 등록과 달라진다
    @Size(max = 100) @Pattern(regexp = "(?s).*\\S.*", message = "공백일 수 없습니다") @StorableText String name,

    @Schema(description = "소개", example = "새벽에 녹음한 곡을 올립니다.", nullable = true)
    @StorableText String bio,

    @Schema(description = "장르 코드 목록. 보내면 장르 전체를 이 목록으로 바꾼다. 빈 배열이면 장르를 모두 지운다. "
        + "최대 3개이고 같은 코드를 두 번 넣을 수 없다. 새로 넣는 코드는 GET /music/genres가 돌려주는 code만 쓸 수 있다",
        example = "[\"folk\", \"jazz\"]", nullable = true)
    List<@NotBlank @Size(max = 40) @StorableText String> genreCodes
) {

    public UpdateArtistCommand toCommand(UUID artistId, UUID creatorId) {
        return new UpdateArtistCommand(artistId, creatorId, name, bio, genreCodes == null ? null : List.copyOf(genreCodes));
    }
}
