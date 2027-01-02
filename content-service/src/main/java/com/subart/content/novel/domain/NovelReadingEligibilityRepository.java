package com.subart.content.novel.domain;

import java.util.List;
import java.util.Optional;

// 열람 자격 저장소. 구현은 infrastructure의 NovelReadingEligibilityRepositoryImpl이 한다.
public interface NovelReadingEligibilityRepository {

    // 고치려고 읽는다. 트랜잭션이 끝날 때까지 행을 잠가 같은 이용권의 이벤트가 동시에 반영되지 않게 한다.
    Optional<NovelReadingEligibility> findForUpdate(Long rentalEntitlementId);

    // 이 회원이 이 회차를 대여한 자격을 모두 읽는다. 대여 기간이 늦게 끝나는 것부터다. 같은 회차를 다시 대여했으면 여러 개다.
    List<NovelReadingEligibility> findAll(Long userId, Long unitId);

    // 위와 같은 자격을 고치려고 읽는다. 트랜잭션이 끝날 때까지 행을 잠그고, 잠근 뒤의 상태를 돌려준다.
    // 본문을 처음 보낸 시각을 적는 일이 겹치거나, 환불하려고 열람을 멈추는 일과 엇갈리지 않게 한다(ND-17).
    List<NovelReadingEligibility> findAllForUpdate(Long userId, Long unitId);

    void save(NovelReadingEligibility eligibility);
}
