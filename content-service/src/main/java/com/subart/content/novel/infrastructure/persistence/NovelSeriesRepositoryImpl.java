package com.subart.content.novel.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelSeries;
import com.subart.content.novel.domain.NovelSeriesRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// domain의 NovelSeriesRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelSeriesRepositoryImpl implements NovelSeriesRepository {

    private static final String SEASON_NO_UNIQUE = "uq_novel_season_series_no";

    private final NovelSeriesJpaRepository novelSeriesJpaRepository;

    @Override
    public Optional<NovelSeries> findById(Long id) {
        return novelSeriesJpaRepository.findById(id);
    }

    // 새 시리즈(id가 없다)만 save로 넘긴다. 읽어 온 시리즈는 Hibernate가 바뀐 곳을 알고 있어서 flush만 하면 된다.
    // flush는 SQL을 바로 내보낸다. 커밋 때까지 미루면 충돌이 서비스 밖에서 터져 오류 코드로 바꿀 수 없다.
    @Override
    public void save(NovelSeries series) {
        try {
            if (series.getId() == null) {
                novelSeriesJpaRepository.save(series);
            }
            novelSeriesJpaRepository.flush();
        } catch (ConcurrencyFailureException e) {       // revision이 다르거나, 두 요청이 서로를 기다려 DB가 하나를 끊은 경우(교착 상태)
            throw new BusinessException(NovelErrorCode.SERIES_EDIT_CONFLICT);
        } catch (DataIntegrityViolationException e) {
            // 두 요청이 같은 번호의 시즌을 함께 넣으면 revision을 비교하기 전에 유일 조건에 먼저 걸린다.
            if (e.getCause() instanceof ConstraintViolationException violation
                && SEASON_NO_UNIQUE.equalsIgnoreCase(violation.getConstraintName())) {
                throw new BusinessException(NovelErrorCode.SERIES_EDIT_CONFLICT);
            }
            throw e;
        }
    }
}
