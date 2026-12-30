package com.subart.content.music.presentation;

import com.subart.content.common.presentation.dto.ProblemResponse;
import com.subart.content.music.application.MusicTrackCommandService;
import com.subart.content.music.application.MusicTrackQueryService;
import com.subart.content.music.application.info.MusicTrackInfo;
import com.subart.content.music.application.info.MusicTrackPriceInfo;
import com.subart.content.music.presentation.dto.AddTrackPriceRequest;
import com.subart.content.music.presentation.dto.CreateTrackRequest;
import com.subart.content.music.presentation.dto.TrackPriceResponse;
import com.subart.content.music.presentation.dto.TrackResponse;
import com.subart.content.music.presentation.dto.UpdateTrackRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

// 트랙 등록, 수정, 조회(F-M04, F-M08)와 가격 추가(F-M06).
// 요청을 Command로 바꿔 서비스에 넘기고, 결과(Info, View)를 응답으로 바꾼다. 규칙은 여기서 판단하지 않는다.
@Tag(name = "음악 트랙", description = "트랙의 등록, 수정, 조회와 가격")
@RestController
@RequestMapping("/music/tracks")
public class MusicTrackController {

    private final MusicTrackQueryService trackQueryService;
    private final MusicTrackCommandService trackCommandService;

    public MusicTrackController(MusicTrackQueryService trackQueryService, MusicTrackCommandService trackCommandService) {
        this.trackQueryService = trackQueryService;
        this.trackCommandService = trackCommandService;
    }

    @Operation(operationId = "getTrack", summary = "트랙 조회", description = TrackApiDocs.GET_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "트랙과 현재 가격",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TrackResponse.class)))
    @ApiResponse(responseCode = "400", description = "`trackId`가 UUID 형식이 아니거나 `creatorId`가 숫자가 아니다. `code`는 `BAD_REQUEST`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "BAD_REQUEST", value = TrackApiDocs.EXAMPLE_BAD_ID)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 트랙이 없거나, 공개되지 않은 남의 트랙이다. `code`는 `TRACK_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_NOT_FOUND", value = TrackApiDocs.EXAMPLE_NOT_FOUND)))
    @GetMapping("/{trackId}")
    public TrackResponse get(
            @Parameter(description = "트랙 식별자(UUID)", example = TrackApiDocs.EXAMPLE_TRACK_ID)
            @PathVariable UUID trackId,
            @Parameter(description = TrackApiDocs.OPTIONAL_CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader(required = false) Long creatorId) {
        return TrackResponse.from(trackQueryService.getTrack(trackId, creatorId));
    }

    @Operation(operationId = "createTrack", summary = "트랙 등록", description = TrackApiDocs.CREATE_DESCRIPTION)
    @ApiResponse(responseCode = "201", description = "등록했다. `Location` 헤더에 새 트랙의 경로가 있다",
        headers = @Header(name = "Location", description = "새 트랙의 경로",
            schema = @Schema(type = "string", example = "/music/tracks/" + TrackApiDocs.EXAMPLE_TRACK_ID)),
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TrackResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 항목의 형식이 틀렸거나 필수 항목이 없다. 어떤 항목인지 `errors`에 있다
        - `TRACK_INST_LYRICS_NOT_ALLOWED`: 연주곡인데 가사나 가사 언어가 있다
        - `TRACK_CREDIT_INVALID`: 같은 역할에 같은 이름이 두 번 들어 있다
        - `TRACK_CREDIT_ARTIST_NOT_FOUND`: 크레딧의 `artistId`가 가리키는 아티스트가 없다
        - `GENRE_NOT_SELECTABLE`: 없는 장르이거나 꺼 둔 장르다
        - `BAD_REQUEST`: 본문이 JSON이 아니거나, `creatorId`, `genreId`가 숫자가 아니거나, `role`과 `aiDisclosure`에 없는 값이 있다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = {
                @ExampleObject(name = "VALIDATION_FAILED", value = TrackApiDocs.EXAMPLE_VALIDATION_FAILED),
                @ExampleObject(name = "TRACK_INST_LYRICS_NOT_ALLOWED", value = TrackApiDocs.EXAMPLE_INST_LYRICS)}))
    @ApiResponse(responseCode = "401", description = "`creatorId` 헤더가 없다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "LOGIN_REQUIRED", value = TrackApiDocs.EXAMPLE_LOGIN_REQUIRED)))
    @ApiResponse(responseCode = "403", description = """
        할 수 없는 사람이다. `code`로 구분한다.
        - `ARTIST_NOT_OWNED`: 대표 아티스트가 다른 창작자의 것이다
        - `CREATOR_REQUIRED`: 창작자가 아니다. 지금은 창작자 확인이 임시 구현이어서 나오지 않는다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NOT_OWNED", value = TrackApiDocs.EXAMPLE_ARTIST_NOT_OWNED)))
    @ApiResponse(responseCode = "404", description = "대표 아티스트가 없다. `code`는 `ARTIST_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ARTIST_NOT_FOUND", value = TrackApiDocs.EXAMPLE_ARTIST_NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "다른 트랙이 그 ISRC를 쓰고 있다. `code`는 `ISRC_DUPLICATED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "ISRC_DUPLICATED", value = TrackApiDocs.EXAMPLE_ISRC_DUPLICATED)))
    @PostMapping
    public ResponseEntity<TrackResponse> create(
            @Parameter(description = ArtistApiDocs.CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader Long creatorId,
            @Valid @RequestBody CreateTrackRequest request) {
        MusicTrackInfo info = trackCommandService.create(request.toCommand(creatorId));
        return ResponseEntity
            .created(URI.create("/music/tracks/" + info.id()))
            .body(TrackResponse.from(info));
    }

    @Operation(operationId = "updateTrack", summary = "트랙 수정", description = TrackApiDocs.UPDATE_DESCRIPTION)
    @ApiResponse(responseCode = "200", description = "고친 뒤의 트랙",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TrackResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        요청이 규칙에 맞지 않는다. `code`로 구분한다. 등록과 같다.
        - `VALIDATION_FAILED`, `TRACK_INST_LYRICS_NOT_ALLOWED`, `TRACK_CREDIT_INVALID`, `TRACK_CREDIT_ARTIST_NOT_FOUND`, \
        `GENRE_NOT_SELECTABLE`, `BAD_REQUEST`""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = {
                @ExampleObject(name = "VALIDATION_FAILED", value = TrackApiDocs.EXAMPLE_VALIDATION_FAILED),
                @ExampleObject(name = "TRACK_INST_LYRICS_NOT_ALLOWED", value = TrackApiDocs.EXAMPLE_INST_LYRICS)}))
    @ApiResponse(responseCode = "401", description = "`creatorId` 헤더가 없다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "LOGIN_REQUIRED", value = TrackApiDocs.EXAMPLE_LOGIN_REQUIRED)))
    @ApiResponse(responseCode = "403", description = "요청한 창작자가 이 트랙의 소유자가 아니다. `code`는 `TRACK_NOT_OWNED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_NOT_OWNED", value = TrackApiDocs.EXAMPLE_NOT_OWNED)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 트랙이 없다. `code`는 `TRACK_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_NOT_FOUND", value = TrackApiDocs.EXAMPLE_NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = """
        지금 상태와 부딪힌다. `code`로 구분한다.
        - `TRACK_EDIT_CONFLICT`: 처리하는 동안 다른 요청이 이 트랙을 먼저 바꿨다. 트랙을 다시 조회한 뒤 시도한다
        - `ISRC_DUPLICATED`: 다른 트랙이 그 ISRC를 쓰고 있다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = {
                @ExampleObject(name = "TRACK_EDIT_CONFLICT", value = TrackApiDocs.EXAMPLE_EDIT_CONFLICT),
                @ExampleObject(name = "ISRC_DUPLICATED", value = TrackApiDocs.EXAMPLE_ISRC_DUPLICATED)}))
    @PatchMapping("/{trackId}")
    public TrackResponse update(
            @Parameter(description = "트랙 식별자(UUID)", example = TrackApiDocs.EXAMPLE_TRACK_ID)
            @PathVariable UUID trackId,
            @Parameter(description = ArtistApiDocs.CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader Long creatorId,
            @Valid @RequestBody UpdateTrackRequest request) {
        return TrackResponse.from(trackCommandService.update(request.toCommand(trackId, creatorId)));
    }

    @Operation(operationId = "addTrackPrice", summary = "트랙 가격 추가", description = TrackApiDocs.ADD_PRICE_DESCRIPTION)
    @ApiResponse(responseCode = "201", description = "새 가격 버전을 더했고 현재 가격이 됐다",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TrackPriceResponse.class)))
    @ApiResponse(responseCode = "200", description = "지금과 같은 금액이다. 새로 더하지 않고 현재 가격 버전을 돌려준다",
        content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = TrackPriceResponse.class)))
    @ApiResponse(responseCode = "400", description = """
        금액이 규칙에 맞지 않는다. `code`로 구분한다.
        - `VALIDATION_FAILED`: 금액이 없거나 100원보다 작거나 1,000,000원보다 크다
        - `TRACK_PRICE_INVALID`: 1원 단위가 아니다
        - `BAD_REQUEST`: 본문이 JSON이 아니거나, `trackId`가 UUID 형식이 아니거나, 금액과 `creatorId`가 숫자가 아니다""",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_PRICE_INVALID", value = TrackApiDocs.EXAMPLE_PRICE_INVALID)))
    @ApiResponse(responseCode = "401", description = "`creatorId` 헤더가 없다. `code`는 `LOGIN_REQUIRED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "LOGIN_REQUIRED", value = TrackApiDocs.EXAMPLE_LOGIN_REQUIRED)))
    @ApiResponse(responseCode = "403", description = "요청한 창작자가 이 트랙의 소유자가 아니다. `code`는 `TRACK_NOT_OWNED`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_NOT_OWNED", value = TrackApiDocs.EXAMPLE_NOT_OWNED)))
    @ApiResponse(responseCode = "404", description = "그 식별자의 트랙이 없다. `code`는 `TRACK_NOT_FOUND`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_NOT_FOUND", value = TrackApiDocs.EXAMPLE_NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "처리하는 동안 다른 요청이 이 트랙을 먼저 바꿨다. `code`는 `TRACK_EDIT_CONFLICT`",
        content = @Content(mediaType = ArtistApiDocs.PROBLEM_JSON, schema = @Schema(implementation = ProblemResponse.class),
            examples = @ExampleObject(name = "TRACK_EDIT_CONFLICT", value = TrackApiDocs.EXAMPLE_EDIT_CONFLICT)))
    @PostMapping("/{trackId}/prices")
    public ResponseEntity<TrackPriceResponse> addPrice(
            @Parameter(description = "트랙 식별자(UUID)", example = TrackApiDocs.EXAMPLE_TRACK_ID)
            @PathVariable UUID trackId,
            @Parameter(description = ArtistApiDocs.CREATOR_ID_HEADER, example = ArtistApiDocs.EXAMPLE_CREATOR_ID)
            @RequestHeader Long creatorId,
            @Valid @RequestBody AddTrackPriceRequest request) {
        MusicTrackPriceInfo info = trackCommandService.addPrice(request.toCommand(trackId, creatorId));
        return ResponseEntity
            .status(info.added() ? HttpStatus.CREATED : HttpStatus.OK)
            .body(TrackPriceResponse.from(info));
    }
}
