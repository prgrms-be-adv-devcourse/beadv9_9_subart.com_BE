package com.subart.content.music.presentation;

import com.subart.content.music.application.MusicGenreQueryService;
import com.subart.content.music.presentation.dto.GenreResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "음악 장르", description = "장르 기준 정보")
@RestController
@RequestMapping("/music/genres")
public class MusicGenreController {

    private final MusicGenreQueryService genreQueryService;

    public MusicGenreController(MusicGenreQueryService genreQueryService) {
        this.genreQueryService = genreQueryService;
    }

    @Operation(
        summary = "장르 목록 조회",
        description = "새로 고를 수 있는 장르를 표시 순서대로 돌려준다. 로그인하지 않아도 부를 수 있다.")
    @ApiResponse(responseCode = "200", description = "활성 장르의 목록. 없으면 빈 배열")
    @GetMapping
    public List<GenreResponse> list() {
        return genreQueryService.findActiveGenres().stream()
            .map(GenreResponse::from)
            .toList();
    }
}
