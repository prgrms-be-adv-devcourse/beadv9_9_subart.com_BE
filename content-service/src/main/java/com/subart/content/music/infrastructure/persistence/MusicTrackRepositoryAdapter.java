package com.subart.content.music.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.content.music.domain.Isrc;
import com.subart.content.music.domain.MusicErrorCode;
import com.subart.content.music.domain.MusicTrack;
import com.subart.content.music.domain.MusicTrackRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// domain의 MusicTrackRepository를 Spring Data JPA로 구현한다. 엔터티를 그대로 받고 돌려준다.
@Repository
class MusicTrackRepositoryAdapter implements MusicTrackRepository {

    private static final String ISRC_UNIQUE = "uq_music_track_isrc";
    private static final String CREDIT_UNIQUE = "uq_music_track_credit_track_role_name";
    private static final String PRICE_TIME_UNIQUE = "uq_music_track_price_version_track_effective_at";

    private final MusicTrackJpaRepository jpaRepository;

    MusicTrackRepositoryAdapter(MusicTrackJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MusicTrack> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public boolean existsByIsrc(Isrc isrc) {
        return jpaRepository.existsByIsrc(isrc);
    }

    // 새 트랙(id가 없다)만 save로 넘긴다. 읽어 온 트랙은 Hibernate가 바뀐 곳을 알고 있어서 flush만 하면 된다.
    // 읽어 온 트랙에도 save를 부르면 merge가 되어, 새 크레딧과 가격은 복사본이 저장되고 넘긴 객체에는 id가 채워지지 않는다.
    // flush는 SQL을 바로 내보낸다. 커밋 때까지 미루면 충돌이 서비스 밖에서 터져 오류 코드로 바꿀 수 없다.
    @Override
    public void save(MusicTrack track) {
        try {
            if (track.getId() == null) {
                jpaRepository.save(track);
            }
            jpaRepository.flush();
        } catch (ConcurrencyFailureException e) {       // revision이 다르거나, 두 요청이 서로를 기다려 DB가 하나를 끊은 경우(교착 상태)
            throw new BusinessException(MusicErrorCode.TRACK_EDIT_CONFLICT);
        } catch (DataIntegrityViolationException e) {
            if (violates(e, ISRC_UNIQUE)) {
                throw new BusinessException(MusicErrorCode.ISRC_DUPLICATED);
            }
            // 겹친 두 요청이 같은 크레딧이나 같은 시각의 가격을 넣으면 revision을 비교하기 전에 유일 조건에 먼저 걸린다.
            // 한 요청 안에서 겹치는 것은 MusicTrack이 이미 막았으므로, 여기까지 온 것은 겹친 수정이다.
            if (violates(e, CREDIT_UNIQUE) || violates(e, PRICE_TIME_UNIQUE)) {
                throw new BusinessException(MusicErrorCode.TRACK_EDIT_CONFLICT);
            }
            throw e;
        }
    }

    // 위반한 제약의 이름을 본다. 다른 제약 위반까지 바꾸지 않으려는 것이다.
    private static boolean violates(DataIntegrityViolationException e, String constraintName) {
        return e.getCause() instanceof ConstraintViolationException violation
            && constraintName.equalsIgnoreCase(violation.getConstraintName());
    }
}
