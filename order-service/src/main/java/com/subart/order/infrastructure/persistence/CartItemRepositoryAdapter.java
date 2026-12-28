package com.subart.order.infrastructure.persistence;

import com.subart.common.error.BusinessException;
import com.subart.order.domain.OrderErrorCode;
import com.subart.order.domain.cart.CartItem;
import com.subart.order.domain.cart.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

// domain의 CartItemRepository를 Spring Data JPA로 구현한다.
@Repository
@RequiredArgsConstructor
class CartItemRepositoryAdapter implements CartItemRepository {

    private static final String MEMBER_UNIT_UNIQUE = "uq_cart_item_member_unit";

    private final CartItemJpaRepository jpaRepository;

    @Override
    public List<CartItem> findByMember(UUID memberId) {
        return jpaRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId);
    }

    // SQL을 바로 내보낸다. 커밋 때까지 미루면 유니크 위반이 서비스 밖에서 터져 오류 코드로 바꿀 수 없다.
    @Override
    public CartItem save(CartItem item) {
        try {
            return jpaRepository.saveAndFlush(item);
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && MEMBER_UNIT_UNIQUE.equalsIgnoreCase(violation.getConstraintName()))
                throw new BusinessException(OrderErrorCode.CART_ITEM_DUPLICATED);
            throw e;
        }
    }

    @Override
    public void delete(UUID memberId, Collection<UUID> unitIds) {
        jpaRepository.deleteItems(memberId, unitIds);
    }
}
