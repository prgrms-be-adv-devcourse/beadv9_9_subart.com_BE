package com.subart.content.music.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.content.common.domain.AiDisclosure;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.willThrow;

// DB가 알린 오류를 어떤 오류 코드로 바꾸는지 본다. 실제 DB에서 만들기 어려운 오류만 목으로 던진다.
@ExtendWith(MockitoExtension.class)
class MusicTrackRepositoryAdapterTest {

    private final MusicTrack track = MusicTrack.create(UUID.randomUUID(), UUID.randomUUID(),
        new MusicTrackDetails("첫차", null, null, null, null, false, false, AiDisclosure.NOT_DECLARED), List.of());

    @Mock
    private MusicTrackJpaRepository jpaRepository;

    @InjectMocks
    private MusicTrackRepositoryAdapter adapter;

    @Test
    @DisplayName("두 요청이 서로를 기다려 DB가 하나를 끊으면(교착 상태) 겹친 수정으로 알린다")
    void deadlockBecomesEditConflict() {
        willThrow(new CannotAcquireLockException("deadlock detected")).given(jpaRepository).flush();

        BusinessException e = assertThrows(BusinessException.class, () -> adapter.save(track));

        assertEquals(MusicErrorCode.TRACK_EDIT_CONFLICT, e.getErrorCode());
    }

    @Test
    @DisplayName("모르는 제약 위반은 다른 오류로 바꾸지 않고 그대로 던진다")
    void keepsUnknownViolation() {
        willThrow(new DataIntegrityViolationException("unknown")).given(jpaRepository).flush();

        assertThrows(DataIntegrityViolationException.class, () -> adapter.save(track));
    }
}
