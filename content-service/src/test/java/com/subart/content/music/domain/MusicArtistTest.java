package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import com.subart.common.error.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MusicArtistTest {

    // 목 데이터
    private static final UUID OWNER = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final MusicGenreCode FOLK = new MusicGenreCode("folk");
    private static final MusicGenreCode ROCK = new MusicGenreCode("rock");
    private static final MusicGenreCode JAZZ = new MusicGenreCode("jazz");
    private static final MusicGenreCode POP = new MusicGenreCode("pop");

    @Test
    @DisplayName("만들면 식별자가 채워지고 소유 창작자, 활동명, 소개, 장르가 들어간다")
    void createsArtist() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", "늦은 밤의 포크", List.of(FOLK, ROCK));

        assertThat(artist.getId()).isNotNull();
        assertThat(artist.getId().version()).isEqualTo(7);
        assertThat(artist.getOwnerCreatorId()).isEqualTo(OWNER);
        assertThat(artist.getName()).isEqualTo("새벽 라디오");
        assertThat(artist.getBio()).isEqualTo("늦은 밤의 포크");
        assertThat(artist.getGenres()).containsExactlyInAnyOrder(FOLK, ROCK);
    }

    @Test
    @DisplayName("소개와 장르 없이 만들 수 있다")
    void createsWithoutBioAndGenres() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        assertThat(artist.getBio()).isNull();
        assertThat(artist.getGenres()).isEmpty();
    }

    @Test
    @DisplayName("소유 창작자 없이는 만들 수 없다")
    void rejectsMissingOwner() {
        assertThatThrownBy(() -> MusicArtist.create(null, "새벽 라디오", null, List.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("활동명이 비었으면 만들 수 없다")
    void rejectsBlankName(String name) {
        assertThatThrownBy(() -> MusicArtist.create(OWNER, name, null, List.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("활동명은 100자까지 받고 101자는 받지 않는다")
    void limitsNameLength() {
        assertThat(MusicArtist.create(OWNER, "가".repeat(100), null, List.of()).getName()).hasSize(100);
        assertThatThrownBy(() -> MusicArtist.create(OWNER, "가".repeat(101), null, List.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("장르는 3개까지 받고 4개는 받지 않는다")
    void limitsGenreCount() {
        assertThat(MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, ROCK, JAZZ)).getGenres()).hasSize(3);
        assertErrorCode(() -> MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, ROCK, JAZZ, POP)),
            MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
    }

    @Test
    @DisplayName("같은 장르를 두 번 넣으면 받지 않는다")
    void rejectsDuplicatedGenres() {
        assertErrorCode(() -> MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, new MusicGenreCode("folk"))),
            MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
    }

    @Test
    @DisplayName("활동명을 바꾼다. 비었거나 101자면 바꾸지 않는다")
    void renames() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        artist.rename("한낮 라디오");
        assertThat(artist.getName()).isEqualTo("한낮 라디오");

        assertThatThrownBy(() -> artist.rename(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> artist.rename("가".repeat(101))).isInstanceOf(IllegalArgumentException.class);
        assertThat(artist.getName()).isEqualTo("한낮 라디오");
    }

    @Test
    @DisplayName("소개를 바꾼다")
    void updatesProfile() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", "늦은 밤의 포크", List.of());

        artist.updateProfile("새벽에 녹음한 곡을 올립니다.");

        assertThat(artist.getBio()).isEqualTo("새벽에 녹음한 곡을 올립니다.");
    }

    @Test
    @DisplayName("장르를 바꾸면 이전 장르는 남지 않는다")
    void replacesGenres() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, ROCK));

        artist.changeGenres(List.of(ROCK, JAZZ));

        assertThat(artist.getGenres()).containsExactlyInAnyOrder(ROCK, JAZZ);
    }

    @Test
    @DisplayName("빈 목록으로 바꾸면 장르가 모두 지워진다")
    void clearsGenres() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, ROCK));

        artist.changeGenres(List.of());

        assertThat(artist.getGenres()).isEmpty();
    }

    @Test
    @DisplayName("장르를 4개로 바꾸려 하면 거절하고 이전 장르를 그대로 둔다")
    void keepsGenresWhenChangeIsRejected() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK));

        assertErrorCode(() -> artist.changeGenres(List.of(FOLK, ROCK, JAZZ, POP)), MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
        assertErrorCode(() -> artist.changeGenres(List.of(ROCK, ROCK)), MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);

        assertThat(artist.getGenres()).containsExactly(FOLK);
    }

    private static void assertErrorCode(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
            .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}
