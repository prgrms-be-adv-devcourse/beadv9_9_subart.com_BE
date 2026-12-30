package com.subart.content.music.presentation.dto;

import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.command.CreateArtistCommand;
import com.subart.content.music.application.command.CreateTrackCommand;
import com.subart.content.music.application.command.DeclareRightsCommand;
import com.subart.content.music.application.command.ReplaceTracklistCommand;
import com.subart.content.music.application.command.RightsDeclarationCommand;
import com.subart.content.music.application.command.TrackCreditCommand;
import com.subart.content.music.application.command.TracklistEntryCommand;
import com.subart.content.music.application.command.UpdateArtistCommand;
import com.subart.content.music.application.info.MusicArtistInfo;
import com.subart.content.music.application.info.MusicReleaseInfo;
import com.subart.content.music.application.info.MusicReleaseTrackInfo;
import com.subart.content.music.application.view.MusicArtistView;
import com.subart.content.music.application.view.MusicGenreView;
import com.subart.content.music.domain.MusicCreditRole;
import com.subart.content.music.domain.MusicPublicationStatus;
import com.subart.content.music.domain.MusicReleaseType;
import com.subart.content.music.domain.MusicTrustSociety;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// 요청 DTO → Command, Info·View → 응답 DTO로 값이 제자리에 옮겨지는지 본다.
// 엔터티 → Info·View는 엔터티에 팩토리가 생기면 그 기능의 테스트에서 본다.
class MusicDtoMappingTest {

    private static final Long CREATOR_ID = 1L;
    private static final UUID UUID_CREATOR_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");  // 릴리스와 권리 확인은 아직 UUID다
    private static final Long ARTIST_ID = 11L;
    private static final UUID UUID_ARTIST_ID = UUID.fromString("00000000-0000-7000-8000-000000000002");   // 릴리스는 아직 UUID다
    private static final UUID TRACK_ID = UUID.fromString("00000000-0000-7000-8000-000000000003");
    private static final UUID RELEASE_ID = UUID.fromString("00000000-0000-7000-8000-000000000004");
    private static final UUID AUDIO_VERSION_ID = UUID.fromString("00000000-0000-7000-8000-000000000005");
    private static final Instant NOW = Instant.parse("2026-12-26T00:00:00Z");

    @Test
    @DisplayName("등록 요청의 값과 요청한 창작자가 Command로 옮겨진다")
    void createRequestBecomesCommand() {
        CreateArtistRequest request = new CreateArtistRequest("새벽 밴드", "소개", List.of(1L, 3L));

        assertThat(request.toCommand(CREATOR_ID))
            .isEqualTo(new CreateArtistCommand(CREATOR_ID, "새벽 밴드", "소개", List.of(1L, 3L)));
    }

    @Test
    @DisplayName("등록 요청에 목록이 없으면 Command에는 빈 목록이 들어간다")
    void createRequestWithoutListsUsesEmptyLists() {
        assertThat(new CreateArtistRequest("새벽 밴드", null, null).toCommand(CREATOR_ID).genreIds()).isEqualTo(List.of());

        CreateTrackRequest track = new CreateTrackRequest(ARTIST_ID, "첫 곡", null, null, 1L, null, false, false,
            AiDisclosure.NOT_DECLARED, null);
        assertThat(track.toCommand(CREATOR_ID).credits()).isEqualTo(List.of());
    }

    @Test
    @DisplayName("수정 요청에서 보내지 않은 항목은 Command에서도 null이다")
    void updateRequestKeepsNulls() {
        UpdateArtistRequest request = new UpdateArtistRequest(null, "새 소개", null);

        assertThat(request.toCommand(ARTIST_ID, CREATOR_ID))
            .isEqualTo(new UpdateArtistCommand(ARTIST_ID, CREATOR_ID, null, "새 소개", null));
    }

    @Test
    @DisplayName("트랙 등록 요청의 크레딧은 보낸 순서대로 옮겨진다")
    void trackCreditsKeepOrder() {
        CreateTrackRequest request = new CreateTrackRequest(ARTIST_ID, "첫 곡", "KRA402600001", "ko", 1L, "가사", false, true,
            AiDisclosure.DECLARED_AI,
            List.of(new TrackCreditRequest(MusicCreditRole.COMPOSER, "작곡가", null),
                new TrackCreditRequest(MusicCreditRole.LYRICIST, "작사가", ARTIST_ID)));

        assertThat(request.toCommand(CREATOR_ID)).isEqualTo(new CreateTrackCommand(CREATOR_ID, ARTIST_ID, "첫 곡", "KRA402600001",
            "ko", 1L, "가사", false, true, AiDisclosure.DECLARED_AI,
            List.of(new TrackCreditCommand(MusicCreditRole.COMPOSER, "작곡가", null),
                new TrackCreditCommand(MusicCreditRole.LYRICIST, "작사가", ARTIST_ID))));
    }

    @Test
    @DisplayName("트랙리스트 교체 요청은 revision과 줄을 순서대로 옮긴다")
    void tracklistRequestBecomesCommand() {
        ReplaceTracklistRequest request = new ReplaceTracklistRequest(7L, List.of(
            new TracklistEntryRequest((short) 1, (short) 1, TRACK_ID),
            new TracklistEntryRequest((short) 1, (short) 2, UUID_ARTIST_ID)));

        assertThat(request.toCommand(RELEASE_ID, UUID_CREATOR_ID)).isEqualTo(new ReplaceTracklistCommand(RELEASE_ID, UUID_CREATOR_ID, 7L, List.of(
            new TracklistEntryCommand((short) 1, (short) 1, TRACK_ID),
            new TracklistEntryCommand((short) 1, (short) 2, UUID_ARTIST_ID))));
    }

    @Test
    @DisplayName("권리 확인에서 고지 확인을 보내지 않으면 false로 옮겨진다")
    void rightsAcknowledgementDefaultsToFalse() {
        RightsDeclarationRequest request = new RightsDeclarationRequest(true, MusicTrustSociety.NONE, true, false, null, true, null);
        RightsDeclarationCommand rights = new RightsDeclarationCommand(true, MusicTrustSociety.NONE, true, false, null, true, false);

        assertThat(request.toCommand()).isEqualTo(rights);
        assertThat(request.toCommand(TRACK_ID, AUDIO_VERSION_ID, UUID_CREATOR_ID))
            .isEqualTo(new DeclareRightsCommand(TRACK_ID, AUDIO_VERSION_ID, UUID_CREATOR_ID, rights));
    }

    @Test
    @DisplayName("장르 응답은 표시 이름을 name으로 내보낸다")
    void genreResponseRenamesDisplayName() {
        assertThat(GenreResponse.from(new MusicGenreView(1L, "indie_rock", "인디 록", (short) 10)))
            .isEqualTo(new GenreResponse(1L, "indie_rock", "인디 록", (short) 10));
    }

    @Test
    @DisplayName("Info로 만든 응답과 View로 만든 응답이 같다")
    void responseIsSameFromInfoAndView() {
        MusicArtistInfo info = new MusicArtistInfo(ARTIST_ID, CREATOR_ID, "새벽 밴드", "소개", "artists/a.webp", List.of(3L),
            NOW, NOW);
        MusicArtistView view = new MusicArtistView(ARTIST_ID, "새벽 밴드", "소개", "artists/a.webp", List.of(3L));

        assertThat(ArtistResponse.from(info)).isEqualTo(ArtistResponse.from(view));
        assertThat(ArtistResponse.from(info))
            .isEqualTo(new ArtistResponse(ARTIST_ID, "새벽 밴드", "소개", "artists/a.webp", List.of(3L)));
    }

    @Test
    @DisplayName("릴리스 응답은 트랙리스트를 순서대로 담고 revision을 돌려준다")
    void releaseResponseKeepsTracklist() {
        MusicReleaseInfo info = new MusicReleaseInfo(RELEASE_ID, UUID_ARTIST_ID, UUID_CREATOR_ID, "첫 앨범", MusicReleaseType.SINGLE, "folk",
            null, null, null, false, MusicPublicationStatus.DRAFT, null, null, 3L, NOW, NOW, List.of(
                new MusicReleaseTrackInfo((short) 1, (short) 1, TRACK_ID),
                new MusicReleaseTrackInfo((short) 1, (short) 2, UUID_ARTIST_ID)));

        ReleaseResponse response = ReleaseResponse.from(info);

        assertThat(response.revision()).isEqualTo(3L);
        assertThat(response.tracks()).isEqualTo(List.of(
            new ReleaseTrackResponse((short) 1, (short) 1, TRACK_ID),
            new ReleaseTrackResponse((short) 1, (short) 2, UUID_ARTIST_ID)));
    }
}
