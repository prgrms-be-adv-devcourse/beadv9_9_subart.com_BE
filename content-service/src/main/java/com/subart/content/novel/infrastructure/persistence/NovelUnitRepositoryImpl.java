package com.subart.content.novel.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.content.novel.domain.NovelErrorCode;
import com.subart.content.novel.domain.NovelUnit;
import com.subart.content.novel.domain.NovelUnitRepository;
import com.subart.content.novel.domain.NovelUnitWithSeason;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// domain의 NovelUnitRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelUnitRepositoryImpl implements NovelUnitRepository {

    private static final String EPISODE_NO_UNIQUE = "uq_novel_unit_season_episode_no";

    private final NovelUnitJpaRepository novelUnitJpaRepository;

    @Override
    public Optional<NovelUnit> findById(Long id) {
        return novelUnitJpaRepository.findById(id);
    }

    @Override
    public List<NovelUnitWithSeason> findAllWithSeason(List<Long> unitIds) {
        return novelUnitJpaRepository.findAllWithSeason(unitIds);
    }

    // 새 회차(id가 없다)만 save로 넘기고 바로 flush한다. 까닭은 NovelSeriesRepositoryImpl와 같다.
    @Override
    public void save(NovelUnit unit) {
        try {
            if (unit.getId() == null) {
                novelUnitJpaRepository.save(unit);
            }
            novelUnitJpaRepository.flush();
        } catch (ConcurrencyFailureException e) {       // revision이 다르거나, 두 요청이 서로를 기다려 DB가 하나를 끊은 경우(교착 상태)
            throw new BusinessException(NovelErrorCode.UNIT_EDIT_CONFLICT);
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                && EPISODE_NO_UNIQUE.equalsIgnoreCase(violation.getConstraintName())) {
                throw new BusinessException(NovelErrorCode.UNIT_NUMBER_CONFLICT);
            }
            throw e;
        }
    }
}
