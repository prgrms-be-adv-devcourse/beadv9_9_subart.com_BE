package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.common.error.ErrorCode;
import com.subart.content.common.application.ContentErrorCode;
import com.subart.content.common.application.CreatorVerifier;
import com.subart.content.music.application.command.CreateArtistCommand;
import com.subart.content.music.application.command.UpdateArtistCommand;
import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.domain.MusicArtist;
import com.subart.content.music.domain.MusicArtistRepository;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicGenre;
import com.subart.content.music.domain.MusicGenreRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

// 아티스트 등록과 수정의 확인 순서와 규칙을 본다.
// 저장소와 창작자 확인 포트를 목으로 바꾸고 목 데이터로 답하게 한다. DB와 Docker가 필요 없다.
@ExtendWith(MockitoExtension.class)
class MusicArtistCommandServiceTest {

    // 목 데이터
    private static final Long CREATOR = 1L;
    private static final Long OTHER_CREATOR = 2L;
    private static final UUID ARTIST = UUID.fromString("0193f2a0-7c1e-7b3a-9d42-5e8f1a2b3c4d");
    private static final Long FOLK = 3L;        // 장르의 id
    private static final Long ROCK = 4L;
    private static final Long POP = 5L;
    private static final Long JAZZ = 6L;
    private static final Long OFF = 7L;         // 고를 수 없는 장르

    @Mock
    private MusicArtistRepository artists;

    @Mock
    private MusicGenreRepository genres;

    @Mock
    private CreatorVerifier creators;

    private MusicArtistCommandService service;

    @BeforeEach
    void setUp() {
        service = new MusicArtistCommandService(artists, genres, creators);
    }

    // ---- 등록

    @Test
    @DisplayName("등록: 창작자가 아니면 거절하고 저장소를 부르지 않는다")
    void createRejectsNonCreator() {
        given(creators.isCreator(CREATOR)).willReturn(false);

        assertErrorCode(() -> service.create(new CreateArtistCommand(CREATOR, "새벽 라디오", null, List.of(FOLK))),
            ContentErrorCode.CREATOR_REQUIRED);

        verifyNoInteractions(artists, genres);
    }

    @Test
    @DisplayName("등록: 없는 장르나 꺼 둔 장르가 있으면 거절하고, 어느 장르인지 알린다")
    void createRejectsUnselectableGenre() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        List<MusicGenre> active = activeGenres(ROCK);
        given(genres.findActiveByIds(List.of(ROCK, OFF))).willReturn(active);

        assertThatThrownBy(() -> service.create(new CreateArtistCommand(CREATOR, "새벽 라디오", null, List.of(ROCK, OFF))))
            .isInstanceOfSatisfying(BusinessException.class, e -> {
                assertThat(e.getErrorCode()).isEqualTo(MusicErrorCode.GENRE_NOT_SELECTABLE);
                assertThat(e.getMessage()).contains("7");
            });

        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("등록: 같은 창작자에게 같은 활동명이 있으면 거절한다")
    void createRejectsDuplicatedName() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.existsByOwnerAndName(CREATOR, "새벽 라디오")).willReturn(true);

        assertErrorCode(() -> service.create(new CreateArtistCommand(CREATOR, "새벽 라디오", null, List.of())),
            MusicErrorCode.ARTIST_NAME_DUPLICATED);

        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("등록: 요청한 창작자를 소유자로 저장하고 결과를 돌려준다")
    void createSavesArtistOwnedByRequester() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        List<MusicGenre> active = activeGenres(ROCK, FOLK);
        given(genres.findActiveByIds(List.of(ROCK, FOLK))).willReturn(active);
        given(artists.existsByOwnerAndName(CREATOR, "새벽 라디오")).willReturn(false);
        given(artists.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        MusicArtistInfo info = service.create(new CreateArtistCommand(CREATOR, "새벽 라디오", "늦은 밤의 포크", List.of(ROCK, FOLK)));

        ArgumentCaptor<MusicArtist> saved = ArgumentCaptor.forClass(MusicArtist.class);
        verify(artists).save(saved.capture());
        assertThat(saved.getValue().getOwnerCreatorId()).isEqualTo(CREATOR);
        assertThat(info.ownerCreatorId()).isEqualTo(CREATOR);
        assertThat(info.name()).isEqualTo("새벽 라디오");
        assertThat(info.bio()).isEqualTo("늦은 밤의 포크");
        assertThat(info.id()).isEqualTo(saved.getValue().getId());
        assertThat(info.genreIds()).containsExactly(FOLK, ROCK);     // id 순서
    }

    @Test
    @DisplayName("등록: 장르가 없으면 장르 저장소를 부르지 않는다")
    void createWithoutGenresSkipsGenreLookup() {
        given(creators.isCreator(CREATOR)).willReturn(true);
        given(artists.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        MusicArtistInfo info = service.create(new CreateArtistCommand(CREATOR, "새벽 라디오", null, List.of()));

        assertThat(info.genreIds()).isEmpty();
        verifyNoInteractions(genres);
    }

    // ---- 수정

    @Test
    @DisplayName("수정: 없는 아티스트면 거절한다")
    void updateRejectsUnknownArtist() {
        given(artists.findById(ARTIST)).willReturn(Optional.empty());

        assertErrorCode(() -> service.update(new UpdateArtistCommand(ARTIST, CREATOR, "한낮 라디오", null, null)),
            MusicErrorCode.ARTIST_NOT_FOUND);
    }

    @Test
    @DisplayName("수정: 소유 창작자가 아니면 거절하고 아무것도 바꾸지 않는다")
    void updateRejectsNonOwner() {
        MusicArtist artist = existingArtist("새벽 라디오", "늦은 밤의 포크", FOLK);

        assertErrorCode(() -> service.update(new UpdateArtistCommand(ARTIST, OTHER_CREATOR, "한낮 라디오", null, null)),
            MusicErrorCode.ARTIST_NOT_OWNED);

        assertThat(artist.getName()).isEqualTo("새벽 라디오");
        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("수정: 보낸 항목만 바꾼다")
    void updateChangesOnlyGivenFields() {
        MusicArtist artist = existingArtist("새벽 라디오", "늦은 밤의 포크", FOLK);
        given(artists.save(artist)).willReturn(artist);

        MusicArtistInfo info = service.update(new UpdateArtistCommand(ARTIST, CREATOR, null, "새 소개", null));

        assertThat(info.name()).isEqualTo("새벽 라디오");
        assertThat(info.bio()).isEqualTo("새 소개");
        assertThat(info.genreIds()).containsExactly(FOLK);
        verify(artists, never()).existsByOwnerAndName(any(), anyString());
        verifyNoInteractions(genres);
    }

    @Test
    @DisplayName("수정: 지금 이름을 그대로 보내면 중복을 확인하지 않는다")
    void updateWithSameNameSkipsDuplicateCheck() {
        MusicArtist artist = existingArtist("새벽 라디오", null);
        given(artists.save(artist)).willReturn(artist);

        service.update(new UpdateArtistCommand(ARTIST, CREATOR, "새벽 라디오", null, null));

        verify(artists, never()).existsByOwnerAndName(any(), anyString());
    }

    @Test
    @DisplayName("수정: 같은 창작자의 다른 아티스트가 쓰는 이름이면 거절한다")
    void updateRejectsDuplicatedName() {
        MusicArtist artist = existingArtist("새벽 라디오", null);
        given(artists.existsByOwnerAndName(CREATOR, "한낮 라디오")).willReturn(true);

        assertErrorCode(() -> service.update(new UpdateArtistCommand(ARTIST, CREATOR, "한낮 라디오", null, null)),
            MusicErrorCode.ARTIST_NAME_DUPLICATED);

        assertThat(artist.getName()).isEqualTo("새벽 라디오");
        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("수정: 이미 붙은 장르는 꺼졌어도 둘 수 있고, 새로 넣는 장르만 확인한다")
    void updateKeepsAttachedGenreAndChecksNewOnes() {
        MusicArtist artist = existingArtist("새벽 라디오", null, JAZZ);       // JAZZ는 그 뒤에 꺼졌다고 본다
        List<MusicGenre> active = activeGenres(ROCK);
        given(genres.findActiveByIds(List.of(ROCK))).willReturn(active);
        given(artists.save(artist)).willReturn(artist);

        MusicArtistInfo info = service.update(new UpdateArtistCommand(ARTIST, CREATOR, null, null, List.of(JAZZ, ROCK)));

        assertThat(info.genreIds()).containsExactly(ROCK, JAZZ);
    }

    @Test
    @DisplayName("수정: 새로 넣는 장르를 고를 수 없으면 거절하고 장르를 그대로 둔다")
    void updateRejectsUnselectableNewGenre() {
        MusicArtist artist = existingArtist("새벽 라디오", null, JAZZ);
        given(genres.findActiveByIds(List.of(OFF))).willReturn(List.of());

        assertErrorCode(() -> service.update(new UpdateArtistCommand(ARTIST, CREATOR, null, null, List.of(JAZZ, OFF))),
            MusicErrorCode.GENRE_NOT_SELECTABLE);

        assertThat(artist.getGenreIds()).containsExactly(JAZZ);
        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("수정: 장르가 4개라 거절되면 함께 보낸 활동명과 소개도 바꾸지 않는다")
    void updateChangesNothingWhenGenresAreRejected() {
        MusicArtist artist = existingArtist("새벽 라디오", "늦은 밤의 포크", FOLK);
        List<MusicGenre> active = activeGenres(ROCK, POP, JAZZ);
        given(artists.existsByOwnerAndName(CREATOR, "한낮 라디오")).willReturn(false);
        given(genres.findActiveByIds(List.of(ROCK, POP, JAZZ))).willReturn(active);

        assertErrorCode(() -> service.update(new UpdateArtistCommand(ARTIST, CREATOR, "한낮 라디오", "새 소개",
            List.of(FOLK, ROCK, POP, JAZZ))), MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);

        assertThat(artist.getName()).isEqualTo("새벽 라디오");
        assertThat(artist.getBio()).isEqualTo("늦은 밤의 포크");
        assertThat(artist.getGenreIds()).containsExactly(FOLK);
        verify(artists, never()).save(any());
    }

    @Test
    @DisplayName("수정: 빈 목록을 보내면 장르를 모두 지운다")
    void updateClearsGenresWithEmptyList() {
        MusicArtist artist = existingArtist("새벽 라디오", null, FOLK, ROCK);
        given(artists.save(artist)).willReturn(artist);

        MusicArtistInfo info = service.update(new UpdateArtistCommand(ARTIST, CREATOR, null, null, List.of()));

        assertThat(info.genreIds()).isEmpty();
        verifyNoInteractions(genres);
    }

    // CREATOR가 소유한 아티스트가 저장소에 있다고 답하게 한다.
    private MusicArtist existingArtist(String name, String bio, Long... genreIds) {
        MusicArtist artist = MusicArtist.create(CREATOR, name, bio, List.of(genreIds));
        given(artists.findById(ARTIST)).willReturn(Optional.of(artist));
        return artist;
    }

    // 고를 수 있는 장르들. 서비스는 id만 읽는다.
    // 다른 목의 답을 정하는 도중에 만들면 Mockito가 거절하므로, given(...) 앞줄에서 먼저 만든다.
    private static List<MusicGenre> activeGenres(Long... ids) {
        List<MusicGenre> result = new ArrayList<>();
        for (Long id : ids) {
            MusicGenre genre = mock(MusicGenre.class);
            given(genre.getId()).willReturn(id);
            result.add(genre);
        }
        return result;
    }

    private static void assertErrorCode(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
            .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}
