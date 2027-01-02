package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelReadingEligibility;
import com.subart.content.novel.domain.NovelReadingEligibilityRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// domain의 NovelReadingEligibilityRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class NovelReadingEligibilityRepositoryImpl implements NovelReadingEligibilityRepository {

    private final NovelReadingEligibilityJpaRepository novelReadingEligibilityJpaRepository;
    private final EntityManager entityManager;

    @Override
    public Optional<NovelReadingEligibility> findForUpdate(Long rentalEntitlementId) {
        return novelReadingEligibilityJpaRepository.findForUpdate(rentalEntitlementId);
    }

    @Override
    public List<NovelReadingEligibility> findAll(Long userId, Long unitId) {
        return novelReadingEligibilityJpaRepository.findAllByUserAndUnit(userId, unitId);
    }

    // 같은 트랜잭션에서 잠그지 않고 먼저 읽은 자격이 있으면, Hibernate는 잠그는 쿼리에서도 먼저 읽어 둔 엔터티를 그대로 돌려준다.
    // 그러면 잠금을 기다리는 사이에 다른 요청이 바꾼 값을 보지 못한다. 그래서 잠근 뒤에 DB의 상태로 다시 읽는다.
    @Override
    public List<NovelReadingEligibility> findAllForUpdate(Long userId, Long unitId) {
        List<NovelReadingEligibility> locked = novelReadingEligibilityJpaRepository.findAllForUpdate(userId, unitId);
        locked.forEach(entityManager::refresh);
        return locked;
    }

    @Override
    public void save(NovelReadingEligibility eligibility) {
        novelReadingEligibilityJpaRepository.save(eligibility);
    }
}
