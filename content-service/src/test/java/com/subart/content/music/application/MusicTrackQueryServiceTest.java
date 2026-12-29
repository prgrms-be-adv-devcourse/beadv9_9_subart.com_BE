package com.subart.content.music.application;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.application.view.MusicTrackView;
import com.subart.content.music.domain.Money;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackDetails;
import com.subart.content.music.domain.MusicTrackPriceVersion;
import com.subart.content.music.domain.MusicTrackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;

// 트랙 조회. 아직 공개하지 않은 트랙은 소유 창작자에게만 보인다.
@ExtendWith(MockitoExtension.class)
class MusicTrackQueryServiceTest {

    // 목 데이터
    private static final UUID CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e77");
    private static final UUID OTHER_CREATOR = UUID.fromString("0193e7d2-4b6a-7c11-8f05-2a9b6c3d1e88");
    private static final UUID ARTIST = UUID.fromString("0193e7d2-5c10-7a42-9d3e-6b1f0a8c4e21");
    private static final UUID POLICY = UUID.fromString("0193e7d2-7e32-7c64-9f50-8d312cae6043");

    @Mock
    private MusicTrackRepository tracks;

    private MusicTrackQueryService service;
    private MusicTrack draft;       // CREATOR의 DRAFT 트랙. 가격은 아직 없다

    @BeforeEach
    void setUp() {
        service = new MusicTrackQueryService(tracks);
        draft = MusicTrack.create(CREATOR, ARTIST,
            new MusicTrackDetails("첫차", null, null, null, null, false, false, AiDisclosure.NOT_DECLARED), List.of());
    }

    @Test
    @DisplayName("소유 창작자는 DRAFT 트랙을 볼 수 있다. 가격을 정하지 않았으면 price가 null이다")
    void ownerReadsDraft() {
        given(tracks.findById(draft.getId())).willReturn(Optional.of(draft));

        MusicTrackView view = service.getTrack(draft.getId(), CREATOR);

        assertEquals("첫차", view.title());
        assertNull(view.price());
    }

    @Test
    @DisplayName("가격을 정한 트랙은 현재 가격의 버전과 금액을 함께 준다")
    void readsCurrentPrice() {
        draft.addPrice(Money.trackPrice(new BigDecimal("1000")), POLICY, Instant.parse("2026-12-28T03:00:00Z"));
        MusicTrackPriceVersion current = draft.addPrice(Money.trackPrice(new BigDecimal("1500")), POLICY, Instant.parse("2026-12-28T04:00:00Z"));
        given(tracks.findById(draft.getId())).willReturn(Optional.of(draft));

        MusicTrackView view = service.getTrack(draft.getId(), CREATOR);

        assertEquals(current.getId(), view.price().id());
        assertEquals(new BigDecimal("1500.00"), view.price().amount());
    }

    @Test
    @DisplayName("다른 창작자에게 DRAFT 트랙은 없는 트랙이다")
    void hidesDraftFromOtherCreator() {
        given(tracks.findById(draft.getId())).willReturn(Optional.of(draft));

        BusinessException e = assertThrows(BusinessException.class, () -> service.getTrack(draft.getId(), OTHER_CREATOR));

        assertEquals(MusicErrorCode.TRACK_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("비회원에게 DRAFT 트랙은 없는 트랙이다")
    void hidesDraftFromGuest() {
        given(tracks.findById(draft.getId())).willReturn(Optional.of(draft));

        BusinessException e = assertThrows(BusinessException.class, () -> service.getTrack(draft.getId(), null));

        assertEquals(MusicErrorCode.TRACK_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("없는 트랙이면 거절한다")
    void rejectsUnknownTrack() {
        given(tracks.findById(draft.getId())).willReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> service.getTrack(draft.getId(), CREATOR));

        assertEquals(MusicErrorCode.TRACK_NOT_FOUND, e.getErrorCode());
    }
}
