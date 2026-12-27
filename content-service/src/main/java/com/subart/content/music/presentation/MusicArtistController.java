package com.subart.content.music.presentation;

import com.subart.content.common.presentation.ProblemResponse;
import com.subart.content.music.application.MusicArtistCommandService;
import com.subart.content.music.application.MusicArtistQueryService;
import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.presentation.dto.ArtistResponse;
import com.subart.content.music.presentation.dto.CreateArtistRequest;
import com.subart.content.music.presentation.dto.UpdateArtistRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

// 아티스트 등록, 수정, 조회(F-M01, F-M08).
// 요청을 Command로 바꿔 서비스에 넘기고, 결과(Info, View)를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다.
@Tag(name = "음악 아티스트", description = "아티스트(활동명)의 등록, 수정, 조회")
@RestController
@RequestMapping("/music/artists")
public class MusicArtistController {

    private final MusicArtistQueryService artistQueryService;
    private final MusicArtistCommandService artistCommandService;

    public MusicArtistController(MusicArtistQueryService artistQueryService, MusicArtistCommandService artistCommandService) {
        this.artistQueryService = artistQueryService;
        this.artistCommandService = artistCommandService;
    }

    @Operation(operationId = "getArtist", summary = "아티스트 조회", description = ArtistApiDocs.GET_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "아티스트",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ArtistResponse.class)))
    @ApiResponse(responseCode = "400", description = "`artistId`가 UUID 형식이 아니다. `code`는 `BAD_REQUEST`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "BAD_REQUEST", value = ArtistApiDocs.EXAMPLE_BAD_ID)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 아티스트가 없다. `code`는 `ARTIST_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NOT_FOUND", value = ArtistApiDocs.EXAMPLE_NOT_FOUND)))
    @GetMapping("/{artistId}")
    public ArtistResponse get(
            @Parameter(description = "아티스트 식별자(UUID)", example = ArtistApiDocs.EXAMPLE_ARTIST_ID)
            @PathVariable UUID artistId) {
        return ArtistResponse.from(artistQueryService.getArtist(artistId));
    }

    @Operation(operationId = "createArtist", summary = "아티스트 등록", description = ArtistApiDocs.CREATE_DESCRIPTION)
    @ApiResponse(responseCode = "201", description = "등록했다. `Location` 헤더에 새 아티스트의 경로가 있다",
        headers = @Header(name = "Location", description = "새 아티스트의 경로",
            schema = @Schema(type = "string", example = "/music/artists/" + ArtistApiDocs.EXAMPLE_ARTIST_ID)),
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ArtistResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 활동명이 비었거나 100자를 넘는다. 또는 활동명, 소개, 장르 코드에 NUL 문자(U+0000)가 있다. 어떤 항목이 틀렸는지 `errors`에 있다
        - `ARTIST_NAME_INVALID`: 활동명에 보이는 글자가 없다. 폭 없는 공백(U+200B)이나 한글 채움 문자(U+3164)만 보낸 경우다
        - `ARTIST_GENRE_LIMIT_EXCEEDED`: 장르가 3개를 넘거나 같은 코드가 두 번 들어 있다
        - `GENRE_NOT_SELECTABLE`: 없는 장르 코드이거나 꺼 둔 장르다
        - `BAD_REQUEST`: 본문이 JSON이 아니거나 `creatorId`가 UUID 형식이 아니다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = {
                @ExampleObject(name = "VALIDATION_FAILED", value = ArtistApiDocs.EXAMPLE_VALIDATION_FAILED),
                @ExampleObject(name = "ARTIST_NAME_INVALID", value = ArtistApiDocs.EXAMPLE_NAME_INVALID),
                @ExampleObject(name = "ARTIST_GENRE_LIMIT_EXCEEDED", value = ArtistApiDocs.EXAMPLE_GENRE_LIMIT_EXCEEDED),
                @ExampleObject(name = "GENRE_NOT_SELECTABLE", value = ArtistApiDocs.EXAMPLE_GENRE_NOT_SELECTABLE)}))
    @ApiResponse(responseCode = "401", description = "`creatorId` 헤더가 없다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "LOGIN_REQUIRED", value = ArtistApiDocs.EXAMPLE_LOGIN_REQUIRED)))
    @ApiResponse(responseCode = "403", description = """
        요청한 사람이 창작자가 아니다. `code`는 `CREATOR_REQUIRED`. \
        지금은 창작자 확인이 임시 구현(모든 요청자를 창작자로 본다)이어서 이 응답은 나오지 않는다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "CREATOR_REQUIRED", value = ArtistApiDocs.EXAMPLE_CREATOR_REQUIRED)))
    @ApiResponse(responseCode = "409", description = "같은 창작자에게 같은 활동명의 아티스트가 이미 있다. `code`는 `ARTIST_NAME_DUPLICATED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NAME_DUPLICATED", value = ArtistApiDocs.EXAMPLE_NAME_DUPLICATED)))
    @PostMapping
    public ResponseEntity<ArtistResponse> create(
            @Parameter(description = ArtistApiDocs.CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader UUID creatorId,
            @Valid @RequestBody CreateArtistRequest request) {
        MusicArtistInfo info = artistCommandService.create(request.toCommand(creatorId));
        return ResponseEntity
            .created(URI.create("/music/artists/" + info.id()))
            .body(ArtistResponse.from(info));
    }

    @Operation(operationId = "updateArtist", summary = "아티스트 수정", description = ArtistApiDocs.UPDATE_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "고친 뒤의 아티스트",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ArtistResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 활동명이 공백이거나 100자를 넘는다. 또는 활동명, 소개, 장르 코드에 NUL 문자(U+0000)가 있다. 어떤 항목이 틀렸는지 `errors`에 있다
        - `ARTIST_NAME_INVALID`: 활동명에 보이는 글자가 없다. 전각 공백(U+3000), 폭 없는 공백(U+200B), 한글 채움 문자(U+3164)만 보낸 경우다
        - `ARTIST_GENRE_LIMIT_EXCEEDED`: 장르가 3개를 넘거나 같은 코드가 두 번 들어 있다
        - `GENRE_NOT_SELECTABLE`: 새로 넣은 코드가 없는 장르이거나 꺼 둔 장르다
        - `BAD_REQUEST`: 본문이 JSON이 아니거나 `artistId`, `creatorId`가 UUID 형식이 아니다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = {
                @ExampleObject(name = "VALIDATION_FAILED", value = ArtistApiDocs.EXAMPLE_VALIDATION_FAILED),
                @ExampleObject(name = "ARTIST_NAME_INVALID", value = ArtistApiDocs.EXAMPLE_NAME_INVALID),
                @ExampleObject(name = "ARTIST_GENRE_LIMIT_EXCEEDED", value = ArtistApiDocs.EXAMPLE_GENRE_LIMIT_EXCEEDED),
                @ExampleObject(name = "GENRE_NOT_SELECTABLE", value = ArtistApiDocs.EXAMPLE_GENRE_NOT_SELECTABLE)}))
    @ApiResponse(responseCode = "401", description = "`creatorId` 헤더가 없다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "LOGIN_REQUIRED", value = ArtistApiDocs.EXAMPLE_LOGIN_REQUIRED)))
    @ApiResponse(responseCode = "403", description = "요청한 창작자가 이 아티스트의 소유자가 아니다. `code`는 `ARTIST_NOT_OWNED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NOT_OWNED", value = ArtistApiDocs.EXAMPLE_NOT_OWNED)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 아티스트가 없다. `code`는 `ARTIST_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NOT_FOUND", value = ArtistApiDocs.EXAMPLE_NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "같은 창작자의 다른 아티스트가 그 활동명을 쓰고 있다. `code`는 `ARTIST_NAME_DUPLICATED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NAME_DUPLICATED", value = ArtistApiDocs.EXAMPLE_NAME_DUPLICATED)))
    @PatchMapping("/{artistId}")
    public ArtistResponse update(
            @Parameter(description = "아티스트 식별자(UUID)", example = ArtistApiDocs.EXAMPLE_ARTIST_ID)
            @PathVariable UUID artistId,
            @Parameter(description = ArtistApiDocs.CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader UUID creatorId,
            @Valid @RequestBody UpdateArtistRequest request) {
        return ArtistResponse.from(artistCommandService.update(request.toCommand(artistId, creatorId)));
    }
}
