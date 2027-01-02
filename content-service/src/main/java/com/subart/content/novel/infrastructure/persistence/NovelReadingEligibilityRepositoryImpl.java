package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelReadingEligibility;
import com.subart.content.novel.domain.NovelReadingEligibilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

// domain의 NovelReadingEligibilityRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelReadingEligibilityRepositoryImpl implements NovelReadingEligibilityRepository {

    private final NovelReadingEligibilityJpaRepository novelReadingEligibilityJpaRepository;

    @Override
    public Optional<NovelReadingEligibility> findForUpdate(Long rentalEntitlementId) {
        return novelReadingEligibilityJpaRepository.findForUpdate(rentalEntitlementId);
    }

    @Override
    public void save(NovelReadingEligibility eligibility) {
        novelReadingEligibilityJpaRepository.save(eligibility);
    }
}
