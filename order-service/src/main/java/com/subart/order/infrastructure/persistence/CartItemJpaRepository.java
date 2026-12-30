package com.subart.order.infrastructure.persistence;

import com.subart.order.domain.cart.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

// Spring Data JPA 저장소. 어댑터만 쓴다. application과 domain은 이 타입을 모른다.
interface CartItemJpaRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    // 읽지 않고 바로 지운다. 같은 회차를 동시에 빼도 한쪽이 0건이 될 뿐 오류가 나지 않는다.
    @Modifying
    @Query("delete from CartItem c where c.memberId = :memberId and c.unitId in :unitIds")
    void deleteItems(@Param("memberId") Long memberId, @Param("unitIds") Collection<Long> unitIds);
}
