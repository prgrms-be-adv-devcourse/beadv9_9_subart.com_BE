package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelReadingEligibility;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Spring Data JPA 저장소. NovelReadingEligibilityRepositoryImpl만 쓴다.
interface NovelReadingEligibilityJpaRepository extends JpaRepository<NovelReadingEligibility, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from NovelReadingEligibility e where e.rentalEntitlementId = :rentalEntitlementId")
    Optional<NovelReadingEligibility> findForUpdate(@Param("rentalEntitlementId") Long rentalEntitlementId);

    // 아래 두 쿼리는 인덱스 ix_novel_reading_eligibility_user_unit(user_id, unit_id, ends_at)을 쓴다
    @Query("select e from NovelReadingEligibility e where e.userId = :userId and e.unitId = :unitId order by e.endsAt desc")
    List<NovelReadingEligibility> findAllByUserAndUnit(@Param("userId") Long userId, @Param("unitId") Long unitId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from NovelReadingEligibility e where e.userId = :userId and e.unitId = :unitId order by e.endsAt desc")
    List<NovelReadingEligibility> findAllForUpdate(@Param("userId") Long userId, @Param("unitId") Long unitId);
}
