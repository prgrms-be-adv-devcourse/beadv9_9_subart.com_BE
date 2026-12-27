package com.subart.content.music.domain;

import com.subart.common.error.BusinessException;
import com.subart.common.error.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 아티스트의 불변식. 불변식마다 위반 입력을 거부하는지 본다.
class MusicArtistTest {

    // 목 데이터
    private static final UUID OWNER = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final MusicGenreCode FOLK = new MusicGenreCode("folk");
    private static final MusicGenreCode ROCK = new MusicGenreCode("rock");
    private static final MusicGenreCode JAZZ = new MusicGenreCode("jazz");
    private static final MusicGenreCode POP = new MusicGenreCode("pop");

    // ---- 만들기

    @Test
    @DisplayName("만들면 식별자(UUID v7)가 채워지고 소유 창작자, 활동명, 소개, 장르가 들어간다")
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
    @DisplayName("만들 때마다 식별자가 다르다")
    void createsDistinctIds() {
        MusicArtist first = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());
        MusicArtist second = MusicArtist.create(OWNER, "한낮 라디오", null, List.of());

        assertThat(first.getId()).isNotEqualTo(second.getId());
    }

    @Test
    @DisplayName("소개와 장르 없이 만들 수 있다")
    void createsWithoutBioAndGenres() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        assertThat(artist.getBio()).isNull();
        assertThat(artist.getGenres()).isEmpty();
    }

    // ---- 소유 창작자

    @Test
    @DisplayName("소유 창작자 없이는 만들 수 없다")
    void rejectsMissingOwner() {
        assertThatThrownBy(() -> MusicArtist.create(null, "새벽 라디오", null, List.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("소유 창작자를 바꾸는 메서드가 없고, 다른 것을 바꿔도 소유 창작자는 그대로다")
    void ownerNeverChanges() {
        assertThat(Arrays.stream(MusicArtist.class.getMethods())
            .map(Method::getName)
            .filter(name -> name.toLowerCase().contains("owner")))
            .containsExactly("getOwnerCreatorId");

        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK));
        artist.rename("한낮 라디오");
        artist.updateProfile("새 소개");
        artist.changeGenres(List.of(ROCK));

        assertThat(artist.getOwnerCreatorId()).isEqualTo(OWNER);
    }

    // ---- 활동명

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n", "\u3000", " \u3000 "})     // \u3000은 전각 공백
    @DisplayName("활동명이 없거나 공백뿐이면 만들 수 없다")
    void rejectsBlankName(String name) {
        assertErrorCode(() -> MusicArtist.create(OWNER, name, null, List.of()), MusicErrorCode.ARTIST_NAME_INVALID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "\u00A0", "\u2007", "\u202F",                       // 줄바꿈 없는 공백, 폭이 정해진 공백
        "\u200B", "\u200C", "\u200D", "\u2060", "\uFEFF",   // 폭 없는 공백과 이음 문자
        "\u00AD", "\u061C",                                 // 소프트 하이픈, 방향 표시
        "\u3164", "\u115F", "\u1160", "\uFFA0",             // 한글 채움 문자
        "\u2800",                                           // 점자 빈칸
        "\uFE0F", "\u034F", "\u0301",                       // 변형 선택자와 결합 문자만
        "\uDB40\uDC20",                                     // 태그 공백(U+E0020)
        "\uE000",                                           // 사용자 정의 영역
        " \u200B\u00A0\u3164\uFEFF\u3000 "                  // 여러 가지를 섞은 것
    })
    @DisplayName("보이는 글자가 하나도 없는 활동명으로는 만들 수도 바꿀 수도 없다")
    void rejectsInvisibleName(String name) {
        assertErrorCode(() -> MusicArtist.create(OWNER, name, null, List.of()), MusicErrorCode.ARTIST_NAME_INVALID);

        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());
        assertErrorCode(() -> artist.rename(name), MusicErrorCode.ARTIST_NAME_INVALID);
        assertThat(artist.getName()).isEqualTo("새벽 라디오");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "가", "ㄱ", "a", "1", "!", "+", "一", "あ", "\uD83D\uDE00",         // 한글, 자모, 영문, 숫자, 문장부호, 기호, 한자, 가나, 이모지
        "\u3164가", "\u200B새벽\u200B", "가\u0301", " 새벽 라디오 "          // 보이지 않는 글자가 섞여 있어도 보이는 글자가 있다
    })
    @DisplayName("보이는 글자가 하나라도 있으면 받고, 받은 이름을 그대로 둔다")
    void acceptsNameWithVisibleCharacter(String name) {
        assertThat(MusicArtist.create(OWNER, name, null, List.of()).getName()).isEqualTo(name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u0000", "새벽\u0000라디오", "새벽 라디오\u0000"})
    @DisplayName("NUL 문자가 든 활동명으로는 만들 수도 바꿀 수도 없다. 보이는 글자가 함께 있어도 그렇다")
    void rejectsNameWithNul(String name) {
        assertErrorCode(() -> MusicArtist.create(OWNER, name, null, List.of()), MusicErrorCode.ARTIST_NAME_INVALID);

        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());
        assertErrorCode(() -> artist.rename(name), MusicErrorCode.ARTIST_NAME_INVALID);
        assertEquals("새벽 라디오", artist.getName());
    }

    @Test
    @DisplayName("활동명은 100자까지 받고 101자는 받지 않는다")
    void limitsNameLength() {
        assertThat(MusicArtist.create(OWNER, "가".repeat(100), null, List.of()).getName()).hasSize(100);
        assertErrorCode(() -> MusicArtist.create(OWNER, "가".repeat(101), null, List.of()), MusicErrorCode.ARTIST_NAME_INVALID);
    }

    @Test
    @DisplayName("활동명을 바꾼다")
    void renames() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        artist.rename("한낮 라디오");

        assertThat(artist.getName()).isEqualTo("한낮 라디오");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\u3000"})
    @DisplayName("없거나 공백뿐인 활동명으로는 바꿀 수 없고 이전 이름이 남는다")
    void rejectsRenameToBlank(String name) {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        assertErrorCode(() -> artist.rename(name), MusicErrorCode.ARTIST_NAME_INVALID);

        assertThat(artist.getName()).isEqualTo("새벽 라디오");
    }

    @Test
    @DisplayName("101자 활동명으로는 바꿀 수 없고 이전 이름이 남는다")
    void rejectsRenameToTooLong() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of());

        assertErrorCode(() -> artist.rename("가".repeat(101)), MusicErrorCode.ARTIST_NAME_INVALID);

        assertThat(artist.getName()).isEqualTo("새벽 라디오");
    }

    // ---- 소개

    @Test
    @DisplayName("소개를 바꾼다")
    void updatesProfile() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", "늦은 밤의 포크", List.of());

        artist.updateProfile("새벽에 녹음한 곡을 올립니다.");

        assertThat(artist.getBio()).isEqualTo("새벽에 녹음한 곡을 올립니다.");
    }

    @Test
    @DisplayName("소개는 1,000자까지 받고 1,001자는 받지 않는다")
    void limitsBioLength() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", "가".repeat(1000), List.of());

        assertThrows(IllegalArgumentException.class, () -> artist.updateProfile("나".repeat(1001)));
        assertEquals("가".repeat(1000), artist.getBio());
    }

    @Test
    @DisplayName("NUL 문자가 든 소개로는 만들 수도 바꿀 수도 없고 이전 소개가 남는다")
    void rejectsBioWithNul() {
        assertThrows(IllegalArgumentException.class, () -> MusicArtist.create(OWNER, "새벽 라디오", "늦은 밤\u0000", List.of()));

        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", "늦은 밤의 포크", List.of());
        assertThrows(IllegalArgumentException.class, () -> artist.updateProfile("새벽\u0000"));
        assertEquals("늦은 밤의 포크", artist.getBio());
    }

    // ---- 장르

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
    @DisplayName("장르 목록이 없거나 그 안에 빈 값이 있으면 받지 않는다")
    void rejectsNullGenres() {
        assertThatThrownBy(() -> MusicArtist.create(OWNER, "새벽 라디오", null, null))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MusicArtist.create(OWNER, "새벽 라디오", null, Arrays.asList(FOLK, null)))
            .isInstanceOf(IllegalArgumentException.class);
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
    @DisplayName("장르를 4개나 중복으로 바꾸려 하면 거절하고 이전 장르를 그대로 둔다")
    void keepsGenresWhenChangeIsRejected() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK));

        assertErrorCode(() -> artist.changeGenres(List.of(FOLK, ROCK, JAZZ, POP)), MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
        assertErrorCode(() -> artist.changeGenres(List.of(ROCK, ROCK)), MusicErrorCode.ARTIST_GENRE_LIMIT_EXCEEDED);
        assertThatThrownBy(() -> artist.changeGenres(null)).isInstanceOf(IllegalArgumentException.class);

        assertThat(artist.getGenres()).containsExactly(FOLK);
    }

    @Test
    @DisplayName("내준 장르 목록으로는 넣거나 뺄 수 없다. changeGenres로만 바꾼다")
    void exposesGenresReadOnly() {
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, List.of(FOLK, ROCK, JAZZ));

        assertThatThrownBy(() -> artist.getGenres().add(POP)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> artist.getGenres().remove(FOLK)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> artist.getGenres().clear()).isInstanceOf(UnsupportedOperationException.class);

        assertThat(artist.getGenres()).containsExactlyInAnyOrder(FOLK, ROCK, JAZZ);
    }

    @Test
    @DisplayName("넘긴 목록을 나중에 바꿔도 아티스트의 장르는 그대로다")
    void copiesGivenGenres() {
        List<MusicGenreCode> given = new ArrayList<>(List.of(FOLK, ROCK));
        MusicArtist artist = MusicArtist.create(OWNER, "새벽 라디오", null, given);

        given.add(JAZZ);
        given.add(POP);

        assertThat(artist.getGenres()).containsExactlyInAnyOrder(FOLK, ROCK);
    }

    private static void assertErrorCode(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
            .isInstanceOfSatisfying(BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }
}
