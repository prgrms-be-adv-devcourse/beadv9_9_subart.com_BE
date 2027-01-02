package com.subart.content.novel.infrastructure.persistence;

import com.subart.content.novel.domain.NovelReadingEligibility;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// Spring Data JPA 저장소. NovelReadingEligibilityRepositoryImpl만 쓴다.
interface NovelReadingEligibilityJpaRepository extends JpaRepository<NovelReadingEligibility, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from NovelReadingEligibility e where e.rentalEntitlementId = :rentalEntitlementId")
    Optional<NovelReadingEligibility> findForUpdate(@Param("rentalEntitlementId") Long rentalEntitlementId);
}
