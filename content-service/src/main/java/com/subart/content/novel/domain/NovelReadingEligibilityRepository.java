package com.subart.content.novel.domain;

import java.util.Optional;

// 열람 자격 저장소. 구현은 infrastructure의 NovelReadingEligibilityRepositoryImpl이 한다.
public interface NovelReadingEligibilityRepository {

    // 고치려고 읽는다. 트랜잭션이 끝날 때까지 행을 잠가 같은 이용권의 이벤트가 동시에 반영되지 않게 한다.
    Optional<NovelReadingEligibility> findForUpdate(Long rentalEntitlementId);

    void save(NovelReadingEligibility eligibility);
}
